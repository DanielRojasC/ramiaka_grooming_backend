-- =============================================================================
-- RAMIAKA — backfill: ingresos ACCEPTED (config.status = FINALIZADO) sin atención
-- ADR 0004 (sin Flyway) · ADR 0008 (cita walk-in + attention + checklist)
--
-- Qué hace (idempotente):
--   1) Para cada intake con status FINALIZADO (API ACCEPTED) sin business.attention:
--      - Si no tiene appointment_id: crea cita walk-in (categoría por defecto abajo)
--        y la enlaza al intake.
--      - Crea business.attention en EN PROGRESO.
--      - Siembra attention_checklist desde config.service_step.active.
--   2) Si el intake ACCEPTED ya tiene attention en SIN INICIAR → EN PROGRESO.
--   3) No reabre attentions FINALIZADO (sesión ya cerrada; R2).
--
-- Cómo ejecutar:
--
--   cd ramiaka_grooming_backend
--   PGPASSWORD=1234567 psql -h 127.0.0.1 -p 5432 -U postgres -d ramiaka_db \
--     -f scripts/backfill_accepted_admissions_sessions.sql
--
-- Ajustar v_default_service_category_id en el DO block si el hueco no es CORTE (2).
-- =============================================================================

BEGIN;

DO $$
DECLARE
  v_default_service_category_id bigint := 2; -- CORTE (local 2026-11-28: intake 1 / pet 178)
  v_status_not_started bigint;
  v_status_in_progress bigint;
  v_status_finished bigint;
  v_step_count int;
  r record;
  v_appointment_id bigint;
  v_attention_id bigint;
  v_category_id bigint;
  v_created_sessions int := 0;
  v_created_checklists int := 0;
  v_created_appointments int := 0;
  v_promoted int := 0;
  v_skipped_r2 int := 0;
BEGIN
  SELECT id INTO v_status_not_started FROM config.status WHERE upper(name) = 'SIN INICIAR';
  SELECT id INTO v_status_in_progress FROM config.status WHERE upper(name) = 'EN PROGRESO';
  SELECT id INTO v_status_finished FROM config.status WHERE upper(name) = 'FINALIZADO';

  IF v_status_not_started IS NULL OR v_status_in_progress IS NULL OR v_status_finished IS NULL THEN
    RAISE EXCEPTION 'Faltan filas en config.status (SIN INICIAR / EN PROGRESO / FINALIZADO)';
  END IF;

  IF NOT EXISTS (SELECT 1 FROM config.service_category WHERE id = v_default_service_category_id) THEN
    RAISE EXCEPTION 'default_service_category_id=% no existe', v_default_service_category_id;
  END IF;

  SELECT count(*) INTO v_step_count
  FROM config.service_step
  WHERE service_category_id = v_default_service_category_id AND active = true;
  IF v_step_count = 0 THEN
    RAISE EXCEPTION 'default_service_category_id=% sin service_step activos', v_default_service_category_id;
  END IF;

  FOR r IN
    SELECT
      i.id AS intake_id,
      i.client_id,
      i.pet_id,
      i.appointment_id,
      i.received_at,
      i.accepted_at,
      a.id AS attention_id,
      a.status_id AS attention_status_id
    FROM business.intake i
    JOIN config.status ist ON ist.id = i.status_id
    LEFT JOIN business.attention a ON a.intake_id = i.id
    WHERE upper(ist.name) = 'FINALIZADO'
    ORDER BY i.id
  LOOP
    -- Promote SIN INICIAR → EN PROGRESO
    IF r.attention_id IS NOT NULL AND r.attention_status_id = v_status_not_started THEN
      UPDATE business.attention
      SET status_id = v_status_in_progress,
          finished_at = NULL,
          updated_at = now(),
          notes = CASE
            WHEN notes IS NULL OR notes = '' THEN 'BACKFILL_PROMOTE_IN_PROGRESS'
            ELSE notes
          END
      WHERE id = r.attention_id;
      v_promoted := v_promoted + 1;
      CONTINUE;
    END IF;

    IF r.attention_id IS NOT NULL THEN
      CONTINUE; -- already has session (EN PROGRESO or FINALIZADO)
    END IF;

    -- R2: another active session for same pet
    IF EXISTS (
      SELECT 1
      FROM business.attention ax
      WHERE ax.pet_id = r.pet_id
        AND ax.status_id <> v_status_finished
    ) THEN
      RAISE NOTICE 'SKIP intake %: pet % already has active attention (R2)', r.intake_id, r.pet_id;
      v_skipped_r2 := v_skipped_r2 + 1;
      CONTINUE;
    END IF;

    v_appointment_id := r.appointment_id;
    IF v_appointment_id IS NULL THEN
      INSERT INTO business.appointment (
        client_id, pet_id, service_category_id, status_id,
        scheduled_date, start_time, notes
      ) VALUES (
        r.client_id,
        r.pet_id,
        v_default_service_category_id,
        v_status_in_progress,
        (COALESCE(r.received_at, now()) AT TIME ZONE 'America/Bogota')::date,
        (COALESCE(r.received_at, now()) AT TIME ZONE 'America/Bogota')::time,
        'WALK_IN_BACKFILL_ACCEPTED_INTAKE:' || r.intake_id
      )
      RETURNING id INTO v_appointment_id;

      UPDATE business.intake
      SET appointment_id = v_appointment_id,
          updated_at = now()
      WHERE id = r.intake_id;

      v_created_appointments := v_created_appointments + 1;
    END IF;

    IF EXISTS (SELECT 1 FROM business.attention WHERE appointment_id = v_appointment_id) THEN
      RAISE NOTICE 'SKIP intake %: appointment % already has attention', r.intake_id, v_appointment_id;
      CONTINUE;
    END IF;

    SELECT service_category_id INTO v_category_id
    FROM business.appointment
    WHERE id = v_appointment_id;

    SELECT count(*) INTO v_step_count
    FROM config.service_step
    WHERE service_category_id = v_category_id AND active = true;
    IF v_step_count = 0 THEN
      RAISE EXCEPTION 'intake % category % sin pasos activos; abortando TX', r.intake_id, v_category_id;
    END IF;

    INSERT INTO business.attention (
      appointment_id, intake_id, pet_id, service_category_id,
      status_id, started_at, finished_at, notes
    ) VALUES (
      v_appointment_id,
      r.intake_id,
      r.pet_id,
      v_category_id,
      v_status_in_progress,
      COALESCE(r.accepted_at, r.received_at, now()),
      NULL,
      'BACKFILL_ACCEPTED_INTAKE:' || r.intake_id
    )
    RETURNING id INTO v_attention_id;

    INSERT INTO business.attention_checklist (
      attention_id, service_step_id, status_id, is_done, is_skipped
    )
    SELECT
      v_attention_id,
      ss.id,
      v_status_not_started,
      false,
      false
    FROM config.service_step ss
    WHERE ss.service_category_id = v_category_id
      AND ss.active = true
    ORDER BY ss.id;

    GET DIAGNOSTICS v_step_count = ROW_COUNT;
    v_created_sessions := v_created_sessions + 1;
    v_created_checklists := v_created_checklists + v_step_count;

    RAISE NOTICE 'OK intake % → appointment % attention % checklist %',
      r.intake_id, v_appointment_id, v_attention_id, v_step_count;
  END LOOP;

  RAISE NOTICE 'SUMMARY appointments=% sessions=% checklist_rows=% promoted=% skipped_r2=%',
    v_created_appointments, v_created_sessions, v_created_checklists, v_promoted, v_skipped_r2;
END $$;

-- Verificación post-backfill
SELECT
  i.id AS intake_id,
  i.appointment_id,
  a.id AS attention_id,
  st.name AS attention_status,
  a.service_category_id,
  (SELECT count(*) FROM business.attention_checklist c WHERE c.attention_id = a.id) AS checklist_items
FROM business.intake i
JOIN config.status ist ON ist.id = i.status_id
LEFT JOIN business.attention a ON a.intake_id = i.id
LEFT JOIN config.status st ON st.id = a.status_id
WHERE upper(ist.name) = 'FINALIZADO'
ORDER BY i.id;

COMMIT;
