-- =============================================================================
-- RAMIAKA — Replace all config.service_step rows for category UÑAS Y OIDOS
-- ADR 0004: BD existente; NO es migración Flyway. Script manual one-shot.
--
-- Target category resolution (local inspect 2026-12-07):
--   Exact name UÑAS Y OIDOS (id=5 active). Hex UTF-8 of name:
--   55c39141532059204f49444f53 — Ñ accented; OIDOS without accent on I.
--   This script does NOT touch other categories. Only exact
--   upper(btrim(name)) = 'UÑAS Y OIDOS'.
--
-- Step display names use accented "oídos" to match BAÑO / BAÑO Y CORTE scripts
-- ("Limpieza de oídos"); category name stays as stored in BD (OIDOS).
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
-- Cascade (old UÑAS Y OIDOS steps only — not whole attentions):
--   1) DELETE attention_checklist rows whose service_step_id belongs to
--      UÑAS Y OIDOS
--   2) DELETE those service_step rows
--   3) INSERT the 3 new steps (active=true) in listed order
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
--     -f scripts/replace_unas_y_oidos_service_steps.sql
--
-- Dry-run: change COMMIT to ROLLBACK at the bottom.
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- PREVIEW (commented — run in a read-only session before COMMIT)
-- -----------------------------------------------------------------------------

-- SELECT id, name, active
-- FROM config.service_category
-- WHERE upper(btrim(name)) = 'UÑAS Y OIDOS'
-- ORDER BY id;

-- SELECT ss.id, ss.name, ss.active, ss.service_category_id
-- FROM config.service_step ss
-- JOIN config.service_category sc ON sc.id = ss.service_category_id
-- WHERE upper(btrim(sc.name)) = 'UÑAS Y OIDOS'
-- ORDER BY ss.id;

-- SELECT count(*) AS checklist_rows_for_unas_y_oidos_steps
-- FROM business.attention_checklist ac
-- WHERE ac.service_step_id IN (
--   SELECT ss.id
--   FROM config.service_step ss
--   JOIN config.service_category sc ON sc.id = ss.service_category_id
--   WHERE upper(btrim(sc.name)) = 'UÑAS Y OIDOS'
-- );

DO $$
DECLARE
  v_category_id bigint;
  v_old_step_ids bigint[];
  v_deleted bigint;
  v_inserted bigint;
BEGIN
  -- -------------------------------------------------------------------------
  -- Resolve exact UÑAS Y OIDOS
  -- -------------------------------------------------------------------------
  SELECT sc.id
  INTO v_category_id
  FROM config.service_category sc
  WHERE upper(btrim(sc.name)) = 'UÑAS Y OIDOS';

  IF v_category_id IS NULL THEN
    RAISE EXCEPTION
      'service_category UÑAS Y OIDOS not found (exact name). Present categories: see SELECT name FROM config.service_category.';
  END IF;

  RAISE NOTICE 'Matched service_category UÑAS Y OIDOS id=%', v_category_id;

  SELECT coalesce(array_agg(ss.id ORDER BY ss.id), ARRAY[]::bigint[])
  INTO v_old_step_ids
  FROM config.service_step ss
  WHERE ss.service_category_id = v_category_id;

  RAISE NOTICE 'Old UÑAS Y OIDOS service_step ids=% (count=%)',
    v_old_step_ids,
    cardinality(v_old_step_ids);

  -- -------------------------------------------------------------------------
  -- 1) Cascade: checklist items that reference those steps only
  -- -------------------------------------------------------------------------
  IF cardinality(v_old_step_ids) > 0 THEN
    DELETE FROM business.attention_checklist ac
    WHERE ac.service_step_id = ANY (v_old_step_ids);
    GET DIAGNOSTICS v_deleted = ROW_COUNT;
    RAISE NOTICE
      'Deleted attention_checklist=% rows for old UÑAS Y OIDOS steps',
      v_deleted;

    -- -----------------------------------------------------------------------
    -- 2) Delete previous UÑAS Y OIDOS steps
    -- -----------------------------------------------------------------------
    DELETE FROM config.service_step ss
    WHERE ss.service_category_id = v_category_id;
    GET DIAGNOSTICS v_deleted = ROW_COUNT;
    RAISE NOTICE 'Deleted service_step=% rows for UÑAS Y OIDOS', v_deleted;
  ELSE
    RAISE NOTICE
      'No existing UÑAS Y OIDOS service_step rows; skip cascade delete.';
  END IF;

  -- -------------------------------------------------------------------------
  -- 3) Insert new steps in display order (id ASC = order)
  -- -------------------------------------------------------------------------
  INSERT INTO config.service_step (service_category_id, name, active)
  VALUES
    (v_category_id, 'Corte de uñas', true),
    (v_category_id, 'Limado de uñas', true),
    (v_category_id, 'Limpieza de oídos', true);

  GET DIAGNOSTICS v_inserted = ROW_COUNT;
  RAISE NOTICE 'Inserted service_step=% rows for UÑAS Y OIDOS', v_inserted;

  IF v_inserted <> 3 THEN
    RAISE EXCEPTION
      'Expected 3 new UÑAS Y OIDOS steps, inserted=%', v_inserted;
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
WHERE upper(btrim(sc.name)) = 'UÑAS Y OIDOS'
ORDER BY ss.id;

COMMIT;
-- ROLLBACK;  -- dry-run alternative
