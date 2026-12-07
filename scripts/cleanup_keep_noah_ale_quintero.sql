-- =============================================================================
-- RAMIAKA — DESTRUCTIVE local cleanup: wipe appointments, keep NOAH + Ale Quintero,
--            hard-delete catalog CORTE / SPA
-- ADR 0004: BD existente; NO es migración Flyway. Script manual one-shot.
--
-- ╔═══════════════════════════════════════════════════════════════════════════╗
-- ║  ⚠⚠⚠  BIG WARNING — IRREVERSIBLE HARD DELETE  ⚠⚠⚠                       ║
-- ║                                                                           ║
-- ║  This script PHYSICALLY DELETES:                                          ║
-- ║    • ALL appointments and cascade operational history                     ║
-- ║      (intakes, attentions, checklists, photos, discharges)                ║
-- ║    • ALL pets EXCEPT name exactly NOAH (case-insensitive trim)            ║
-- ║    • ALL clients EXCEPT Ale Quintero (see keep rule below)                ║
-- ║    • Catalog service_category CORTE and SPA + their service_steps         ║
-- ║                                                                           ║
-- ║  Google Calendar: appointment.google_calendar_event_id is wiped with the  ║
-- ║  appointment rows (no separate calendar-link table). External Google      ║
-- ║  events are NOT deleted from Google itself.                               ║
-- ║                                                                           ║
-- ║  Take a backup first. Prefer a maintenance window.                        ║
-- ║  Do NOT run against Contabo / production without an explicit ops          ║
-- ║  decision and a verified backup.                                          ║
-- ║                                                                           ║
-- ║  Dry-run: change COMMIT to ROLLBACK at the bottom.                        ║
-- ╚═══════════════════════════════════════════════════════════════════════════╝
--
-- KEEP RULES (documented; verified with local read-only SELECTs 2026-12-07)
-- ---------------------------------------------------------------------------
-- PET keep:
--   upper(btrim(business.pet.name)) = 'NOAH'
--   Exact match after trim+upper only (e.g. "Noah Jr" is NOT kept).
--
-- CLIENT keep (Ale Quintero) — first match set, then resolve:
--   A) lower(btrim(email)) IN (
--        'alejandraquinteromar@gmail.com',   -- expected from prior context
--        'alejandraquitero@gmail.com'        -- local typo variant observed
--      )
--      OR lower(btrim(email)) LIKE 'alejandra%quinter%@gmail.com'
--   B) OR (first_name ~* '^[[:space:]]*ale(jandra)?[[:space:]]*$'
--          AND last_name ~* 'quintero')
--   C) OR full name (first || ' ' || last) ~* 'ale(jandra)?[[:space:]]+quintero'
--
-- If MULTIPLE clients match: keep preferentially the one that owns the kept
-- NOAH pet (pet.client_id). If still ambiguous, keep the lowest id and RAISE
-- a NOTICE. NOAH is reassigned to the kept client before other clients die.
--
-- Local preview (read-only, before this script was authored):
--   clients=4, pets=4, appointments=21, intakes=16, attentions=12,
--   checklists=59, photos=10, discharges=12, pet_warning=0
--   KEEP pet #942 Noah → client #1491 ale / Quintero / alejandraquitero@gmail.com
--   DELETE pets #178 Luna2, #179 Tabatha, #180 Tabatha
--   DELETE clients #203,#204,#205
--   CORTE id=2 (5 steps), SPA id=6 (6 steps); BAÑO Y CORTE stays
--
-- FK graph (pg_constraint, delete_rule = NO ACTION):
--   attention_checklist → attention, service_step
--   attention_photo     → attention, pet
--   discharge           → attention, appointment, pet
--   attention           → appointment, intake, pet, service_category
--   intake              → appointment, client, pet
--   appointment         → client, pet, service_category
--   pet_warning         → pet
--   pet                 → client
--   service_step        → service_category
-- No intake_photo / incident / separate calendar-link tables present.
--
-- Cascade order (single TRANSACTION):
--   1) Wipe ALL appointment operational data (every appointment, not only CORTE/SPA)
--   2) Resolve Ale Quintero keep-id; reassign NOAH.client_id if needed
--   3) Delete pet_warning for pets that will die; delete non-NOAH pets
--   4) Delete clients except kept Ale Quintero
--   5) Hard-delete CORTE/SPA service_step + service_category
--   6) Reset related sequences to max(id)
--
-- How to run (local only):
--
--   set -a && source .env && set +a
--   PGPASSWORD="$DB_PASSWORD" psql \
--     -h "$(echo "$DB_URL" | sed -E 's|jdbc:postgresql://([^:/]+).*|\1|')" \
--     -p "$(echo "$DB_URL" | sed -E 's|jdbc:postgresql://[^:/]+:([0-9]+)/.*|\1|')" \
--     -U "$DB_USERNAME" \
--     -d "$(echo "$DB_URL" | sed -E 's|.*/([^/?]+).*|\1|')" \
--     -v ON_ERROR_STOP=1 \
--     -f scripts/cleanup_keep_noah_ale_quintero.sql
--
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- PREVIEW (commented — run in a read-only session before COMMIT)
-- -----------------------------------------------------------------------------

-- -- Operational counts
-- SELECT 'appointment' AS t, count(*) FROM business.appointment
-- UNION ALL SELECT 'attention', count(*) FROM business.attention
-- UNION ALL SELECT 'attention_checklist', count(*) FROM business.attention_checklist
-- UNION ALL SELECT 'attention_photo', count(*) FROM business.attention_photo
-- UNION ALL SELECT 'discharge', count(*) FROM business.discharge
-- UNION ALL SELECT 'intake', count(*) FROM business.intake
-- UNION ALL SELECT 'pet', count(*) FROM business.pet
-- UNION ALL SELECT 'pet_warning', count(*) FROM business.pet_warning
-- UNION ALL SELECT 'client', count(*) FROM business.client
-- ORDER BY 1;
--
-- -- NOAH keep candidates
-- SELECT p.id, p.name, p.client_id, c.first_name, c.last_name, c.email
-- FROM business.pet p
-- LEFT JOIN business.client c ON c.id = p.client_id
-- WHERE upper(btrim(p.name)) = 'NOAH'
-- ORDER BY p.id;
--
-- -- Ale Quintero keep candidates
-- SELECT c.id, c.first_name, c.last_name, c.email,
--        (SELECT count(*) FROM business.pet p WHERE p.client_id = c.id) AS pets,
--        EXISTS (
--          SELECT 1 FROM business.pet p
--          WHERE p.client_id = c.id AND upper(btrim(p.name)) = 'NOAH'
--        ) AS owns_noah
-- FROM business.client c
-- WHERE lower(btrim(coalesce(c.email, ''))) IN (
--         'alejandraquinteromar@gmail.com',
--         'alejandraquitero@gmail.com'
--       )
--    OR lower(btrim(coalesce(c.email, ''))) LIKE 'alejandra%quinter%@gmail.com'
--    OR (
--         btrim(coalesce(c.first_name, '')) ~* '^ale(jandra)?$'
--         AND btrim(coalesce(c.last_name, '')) ~* 'quintero'
--       )
--    OR btrim(coalesce(c.first_name, '') || ' ' || coalesce(c.last_name, ''))
--         ~* 'ale(jandra)?[[:space:]]+quintero'
-- ORDER BY c.id;
--
-- -- Pets / clients that would be deleted
-- SELECT p.id, p.name, p.client_id
-- FROM business.pet p
-- WHERE upper(btrim(p.name)) <> 'NOAH'
-- ORDER BY p.id;
--
-- SELECT c.id, c.first_name, c.last_name, c.email
-- FROM business.client c
-- WHERE c.id NOT IN (/* kept client id after resolve */)
-- ORDER BY c.id;
--
-- -- CORTE / SPA (exact name) vs compounds that must remain
-- SELECT sc.id, sc.name, sc.active,
--        (SELECT count(*) FROM config.service_step ss WHERE ss.service_category_id = sc.id) AS steps
-- FROM config.service_category sc
-- WHERE upper(btrim(sc.name)) IN ('CORTE', 'SPA')
--    OR upper(btrim(sc.name)) LIKE '%CORTE%'
--    OR upper(btrim(sc.name)) LIKE '%SPA%'
-- ORDER BY sc.id;

-- -----------------------------------------------------------------------------
-- DESTRUCTIVE WORK
-- -----------------------------------------------------------------------------
DO $$
DECLARE
  v_deleted bigint;
  v_noah_ids bigint[];
  v_noah_id bigint;
  v_noah_client_id bigint;
  v_keep_client_ids bigint[];
  v_keep_client_id bigint;
  v_category_ids bigint[];
  v_step_ids bigint[];
BEGIN
  -- =========================================================================
  -- 1) Wipe ALL appointment-related operational data
  -- =========================================================================
  DELETE FROM business.attention_checklist;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted attention_checklist=% rows', v_deleted;

  DELETE FROM business.attention_photo;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted attention_photo=% rows', v_deleted;

  DELETE FROM business.discharge;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted discharge=% rows', v_deleted;

  DELETE FROM business.attention;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted attention=% rows', v_deleted;

  DELETE FROM business.intake;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted intake=% rows', v_deleted;

  DELETE FROM business.appointment;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted appointment=% rows (incl. google_calendar_event_id column values)', v_deleted;

  -- =========================================================================
  -- 2) Resolve keep targets: NOAH pet(s) + Ale Quintero client
  -- =========================================================================
  SELECT coalesce(array_agg(p.id ORDER BY p.id), ARRAY[]::bigint[])
  INTO v_noah_ids
  FROM business.pet p
  WHERE upper(btrim(p.name)) = 'NOAH';

  IF cardinality(v_noah_ids) = 0 THEN
    RAISE EXCEPTION
      'KEEP RULE FAILED: no pet with upper(btrim(name)) = NOAH. Aborting.';
  END IF;

  IF cardinality(v_noah_ids) > 1 THEN
    RAISE NOTICE
      'Multiple NOAH pets found (%); keeping ALL of them (exact-name rule).',
      v_noah_ids;
  END IF;

  -- Prefer primary NOAH = lowest id for client-ownership preference
  v_noah_id := v_noah_ids[1];
  SELECT p.client_id INTO v_noah_client_id
  FROM business.pet p
  WHERE p.id = v_noah_id;

  SELECT coalesce(array_agg(c.id ORDER BY c.id), ARRAY[]::bigint[])
  INTO v_keep_client_ids
  FROM business.client c
  WHERE lower(btrim(coalesce(c.email, ''))) IN (
          'alejandraquinteromar@gmail.com',
          'alejandraquitero@gmail.com'
        )
     OR lower(btrim(coalesce(c.email, ''))) LIKE 'alejandra%quinter%@gmail.com'
     OR (
          btrim(coalesce(c.first_name, '')) ~* '^ale(jandra)?$'
          AND btrim(coalesce(c.last_name, '')) ~* 'quintero'
        )
     OR btrim(coalesce(c.first_name, '') || ' ' || coalesce(c.last_name, ''))
          ~* 'ale(jandra)?[[:space:]]+quintero';

  IF cardinality(v_keep_client_ids) = 0 THEN
    RAISE EXCEPTION
      'KEEP RULE FAILED: no client matched Ale Quintero (email/name patterns). Aborting.';
  END IF;

  -- Prefer client that owns NOAH; else lowest id
  SELECT c.id
  INTO v_keep_client_id
  FROM business.client c
  WHERE c.id = ANY (v_keep_client_ids)
  ORDER BY
    CASE WHEN c.id = v_noah_client_id THEN 0 ELSE 1 END,
    c.id
  LIMIT 1;

  IF cardinality(v_keep_client_ids) > 1 THEN
    RAISE NOTICE
      'Multiple Ale Quintero candidates %; keeping client_id=% (NOAH owner preferred).',
      v_keep_client_ids, v_keep_client_id;
  END IF;

  RAISE NOTICE
    'Keep targets: noah_pet_ids=%, keep_client_id=%, noah_current_client_id=%',
    v_noah_ids, v_keep_client_id, v_noah_client_id;

  -- Ensure every kept NOAH points at the kept Ale client
  UPDATE business.pet p
  SET client_id = v_keep_client_id,
      updated_at = now()
  WHERE p.id = ANY (v_noah_ids)
    AND p.client_id IS DISTINCT FROM v_keep_client_id;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  IF v_deleted > 0 THEN
    RAISE NOTICE 'Reassigned % NOAH pet(s) to keep_client_id=%', v_deleted, v_keep_client_id;
  END IF;

  -- =========================================================================
  -- 3) Delete non-NOAH pets (+ their warnings)
  -- =========================================================================
  DELETE FROM business.pet_warning pw
  WHERE pw.pet_id IN (
    SELECT p.id FROM business.pet p WHERE upper(btrim(p.name)) <> 'NOAH'
  );
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted pet_warning=% rows (non-NOAH pets)', v_deleted;

  DELETE FROM business.pet p
  WHERE upper(btrim(p.name)) <> 'NOAH';
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted pet=% rows (kept NOAH ids %)', v_deleted, v_noah_ids;

  -- =========================================================================
  -- 4) Delete clients except kept Ale Quintero
  -- =========================================================================
  DELETE FROM business.client c
  WHERE c.id <> v_keep_client_id;
  GET DIAGNOSTICS v_deleted = ROW_COUNT;
  RAISE NOTICE 'Deleted client=% rows (kept client_id=%)', v_deleted, v_keep_client_id;

  -- =========================================================================
  -- 5) Hard-delete CORTE / SPA categories + steps (appointments already gone)
  -- =========================================================================
  SELECT coalesce(array_agg(sc.id ORDER BY sc.id), ARRAY[]::bigint[])
  INTO v_category_ids
  FROM config.service_category sc
  WHERE upper(btrim(sc.name)) IN ('CORTE', 'SPA');

  IF cardinality(v_category_ids) = 0 THEN
    RAISE NOTICE 'No service_category rows matched CORTE/SPA; catalog step skipped.';
  ELSE
    SELECT coalesce(array_agg(ss.id ORDER BY ss.id), ARRAY[]::bigint[])
    INTO v_step_ids
    FROM config.service_step ss
    WHERE ss.service_category_id = ANY (v_category_ids);

    DELETE FROM config.service_step ss
    WHERE ss.service_category_id = ANY (v_category_ids);
    GET DIAGNOSTICS v_deleted = ROW_COUNT;
    RAISE NOTICE 'Deleted service_step=% rows (ids %)', v_deleted, v_step_ids;

    DELETE FROM config.service_category sc
    WHERE sc.id = ANY (v_category_ids);
    GET DIAGNOSTICS v_deleted = ROW_COUNT;
    RAISE NOTICE 'Deleted service_category=% rows (ids %)', v_deleted, v_category_ids;
  END IF;

  -- =========================================================================
  -- 6) Reset sequences (helpful after mass delete)
  -- =========================================================================
  PERFORM setval(
    pg_get_serial_sequence('business.attention_checklist', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.attention_checklist), 1), 1),
    (SELECT max(id) FROM business.attention_checklist) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.attention_photo', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.attention_photo), 1), 1),
    (SELECT max(id) FROM business.attention_photo) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.discharge', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.discharge), 1), 1),
    (SELECT max(id) FROM business.discharge) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.attention', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.attention), 1), 1),
    (SELECT max(id) FROM business.attention) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.intake', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.intake), 1), 1),
    (SELECT max(id) FROM business.intake) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.appointment', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.appointment), 1), 1),
    (SELECT max(id) FROM business.appointment) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.pet_warning', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.pet_warning), 1), 1),
    (SELECT max(id) FROM business.pet_warning) IS NOT NULL
  );
  PERFORM setval(
    pg_get_serial_sequence('business.pet', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.pet), 1), 1),
    true
  );
  PERFORM setval(
    pg_get_serial_sequence('business.client', 'id'),
    greatest(coalesce((SELECT max(id) FROM business.client), 1), 1),
    true
  );
  PERFORM setval(
    pg_get_serial_sequence('config.service_step', 'id'),
    greatest(coalesce((SELECT max(id) FROM config.service_step), 1), 1),
    true
  );
  PERFORM setval(
    pg_get_serial_sequence('config.service_category', 'id'),
    greatest(coalesce((SELECT max(id) FROM config.service_category), 1), 1),
    true
  );

  RAISE NOTICE 'Sequences reset for wiped / trimmed tables.';
END $$;

-- -----------------------------------------------------------------------------
-- Post-delete verification
-- -----------------------------------------------------------------------------
SELECT 'appointment' AS t, count(*) AS leftover FROM business.appointment
UNION ALL SELECT 'attention', count(*) FROM business.attention
UNION ALL SELECT 'attention_checklist', count(*) FROM business.attention_checklist
UNION ALL SELECT 'attention_photo', count(*) FROM business.attention_photo
UNION ALL SELECT 'discharge', count(*) FROM business.discharge
UNION ALL SELECT 'intake', count(*) FROM business.intake
UNION ALL SELECT 'pet', count(*) FROM business.pet
UNION ALL SELECT 'pet_warning', count(*) FROM business.pet_warning
UNION ALL SELECT 'client', count(*) FROM business.client
ORDER BY 1;

SELECT p.id, p.name, p.client_id, c.first_name, c.last_name, c.email
FROM business.pet p
JOIN business.client c ON c.id = p.client_id
ORDER BY p.id;

SELECT c.id, c.first_name, c.last_name, c.email
FROM business.client c
ORDER BY c.id;

SELECT sc.id, sc.name, sc.active,
       (SELECT count(*) FROM config.service_step ss WHERE ss.service_category_id = sc.id) AS steps
FROM config.service_category sc
ORDER BY sc.id;

-- Residual CORTE/SPA must be zero
SELECT 'service_category CORTE/SPA' AS src, count(*) AS leftover
FROM config.service_category sc
WHERE upper(btrim(sc.name)) IN ('CORTE', 'SPA');

-- Default: commit. Change to ROLLBACK for a dry-run that undoes the DELETEs.
COMMIT;
