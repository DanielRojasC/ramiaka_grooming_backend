-- =============================================================================
-- RAMIAKA — Replace all config.service_step rows for category BAÑO Y CORTE
-- ADR 0004: BD existente; NO es migración Flyway. Script manual one-shot.
--
-- Target category resolution (local inspect 2026-12-07):
--   Exact name BAÑO Y CORTE (id=3 active). Hex UTF-8 of name:
--   4241c3914f205920434f525445 — accent on Ñ preserved; no unaccent needed.
--   This script does NOT touch BAÑO (id=1). Only exact upper(btrim(name)) =
--   'BAÑO Y CORTE'.
--
-- Columns used (no sort_order in BD / JPA OfferingStep):
--   config.service_category: id, name, active
--   config.service_step:     id, service_category_id, name, active,
--                            created_at, updated_at (defaults now())
--   business.attention_checklist: id, service_step_id (FK → service_step)
--
-- Display order: repository orders active steps by id ASC
--   (findByCategory_IdAndActiveTrueOrderByIdAsc). Inserts run in the desired
--   sequence so new identity ids preserve order 1..n.
--
-- Cascade (old BAÑO Y CORTE steps only — not whole attentions):
--   1) DELETE attention_checklist rows whose service_step_id belongs to
--      BAÑO Y CORTE
--   2) DELETE those service_step rows
--   3) INSERT the 15 new steps (active=true) in listed order
--   4) Reset config.service_step identity sequence to max(id)
--
-- Unique constraint: uq_service_step_category_name (service_category_id, name)
--
-- How to run (local only; do NOT run against Contabo without explicit ops OK):
--
--   set -a && source .env && set +a
--   PGPASSWORD="$DB_PASSWORD" psql \
--     -h "$(echo "$DB_URL" | sed -E 's|jdbc:postgresql://([^:/]+).*|\1|')" \
--     -p "$(echo "$DB_URL" | sed -E 's|jdbc:postgresql://[^:/]+:([0-9]+)/.*|\1|')" \
--     -U "$DB_USERNAME" \
--     -d "$(echo "$DB_URL" | sed -E 's|.*/([^/?]+).*|\1|')" \
--     -v ON_ERROR_STOP=1 \
--     -f scripts/replace_bano_y_corte_service_steps.sql
--
-- Dry-run: change COMMIT to ROLLBACK at the bottom.
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- PREVIEW (commented — run in a read-only session before COMMIT)
-- -----------------------------------------------------------------------------

-- SELECT id, name, active
-- FROM config.service_category
-- WHERE upper(btrim(name)) IN ('BAÑO', 'BAÑO Y CORTE')
-- ORDER BY id;

-- SELECT ss.id, ss.name, ss.active, ss.service_category_id
-- FROM config.service_step ss
-- JOIN config.service_category sc ON sc.id = ss.service_category_id
-- WHERE upper(btrim(sc.name)) = 'BAÑO Y CORTE'
-- ORDER BY ss.id;

-- SELECT count(*) AS checklist_rows_for_bano_y_corte_steps
-- FROM business.attention_checklist ac
-- WHERE ac.service_step_id IN (
--   SELECT ss.id
--   FROM config.service_step ss
--   JOIN config.service_category sc ON sc.id = ss.service_category_id
--   WHERE upper(btrim(sc.name)) = 'BAÑO Y CORTE'
-- );

DO $$
DECLARE
  v_category_id bigint;
  v_old_step_ids bigint[];
  v_deleted bigint;
  v_inserted bigint;
BEGIN
  -- -------------------------------------------------------------------------
  -- Resolve exact BAÑO Y CORTE (not BAÑO)
  -- -------------------------------------------------------------------------
  SELECT sc.id
  INTO v_category_id
  FROM config.service_category sc
  WHERE upper(btrim(sc.name)) = 'BAÑO Y CORTE';

  IF v_category_id IS NULL THEN
    RAISE EXCEPTION
      'service_category BAÑO Y CORTE not found (exact name). Present categories: see SELECT name FROM config.service_category. BAÑO is intentionally not used.';
  END IF;

  RAISE NOTICE 'Matched service_category BAÑO Y CORTE id=%', v_category_id;

  SELECT coalesce(array_agg(ss.id ORDER BY ss.id), ARRAY[]::bigint[])
  INTO v_old_step_ids
  FROM config.service_step ss
  WHERE ss.service_category_id = v_category_id;

  RAISE NOTICE 'Old BAÑO Y CORTE service_step ids=% (count=%)',
    v_old_step_ids,
    cardinality(v_old_step_ids);

  -- -------------------------------------------------------------------------
  -- 1) Cascade: checklist items that reference those steps only
  -- -------------------------------------------------------------------------
  IF cardinality(v_old_step_ids) > 0 THEN
    DELETE FROM business.attention_checklist ac
    WHERE ac.service_step_id = ANY (v_old_step_ids);
    GET DIAGNOSTICS v_deleted = ROW_COUNT;
    RAISE NOTICE 'Deleted attention_checklist=% rows for old BAÑO Y CORTE steps',
      v_deleted;

    -- -----------------------------------------------------------------------
    -- 2) Delete previous BAÑO Y CORTE steps
    -- -----------------------------------------------------------------------
    DELETE FROM config.service_step ss
    WHERE ss.service_category_id = v_category_id;
    GET DIAGNOSTICS v_deleted = ROW_COUNT;
    RAISE NOTICE 'Deleted service_step=% rows for BAÑO Y CORTE', v_deleted;
  ELSE
    RAISE NOTICE
      'No existing BAÑO Y CORTE service_step rows; skip cascade delete.';
  END IF;

  -- -------------------------------------------------------------------------
  -- 3) Insert new steps in display order (id ASC = order)
  -- -------------------------------------------------------------------------
  INSERT INTO config.service_step (service_category_id, name, active)
  VALUES
    (v_category_id, 'Deslanado', true),
    (v_category_id, 'Corte de uñas', true),
    (v_category_id, 'Limado de uñas', true),
    (v_category_id, 'Limpieza de oídos', true),
    (v_category_id, 'Enjuague bucal', true),
    (v_category_id, 'Jabon en barra', true),
    (v_category_id, 'Masaje', true),
    (v_category_id, 'Shampoo', true),
    (v_category_id, 'Enjuague', true),
    (v_category_id, 'Secado con toalla', true),
    (v_category_id, 'Secado con secador', true),
    (v_category_id, 'Corte', true),
    (v_category_id, 'Decoracion', true),
    (v_category_id, 'Locion', true),
    (v_category_id, 'Humectante de huellas y nariz', true);

  GET DIAGNOSTICS v_inserted = ROW_COUNT;
  RAISE NOTICE 'Inserted service_step=% rows for BAÑO Y CORTE', v_inserted;

  IF v_inserted <> 15 THEN
    RAISE EXCEPTION
      'Expected 15 new BAÑO Y CORTE steps, inserted=%', v_inserted;
  END IF;

  -- -------------------------------------------------------------------------
  -- 4) Reset identity sequence
  -- -------------------------------------------------------------------------
  PERFORM setval(
    pg_get_serial_sequence('config.service_step', 'id'),
    greatest(coalesce((SELECT max(id) FROM config.service_step), 1), 1),
    true
  );
END $$;

-- -----------------------------------------------------------------------------
-- Verification
-- -----------------------------------------------------------------------------
SELECT sc.id AS category_id,
       sc.name AS category,
       ss.id AS step_id,
       ss.name AS step,
       ss.active,
       row_number() OVER (ORDER BY ss.id) AS display_order
FROM config.service_category sc
JOIN config.service_step ss ON ss.service_category_id = sc.id
WHERE upper(btrim(sc.name)) = 'BAÑO Y CORTE'
ORDER BY ss.id;

COMMIT;
-- ROLLBACK;  -- dry-run alternative
