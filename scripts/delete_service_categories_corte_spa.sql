-- =============================================================================
-- OBSOLETE — superseded by scripts/cleanup_keep_noah_ale_quintero.sql
-- =============================================================================
-- This script previously hard-deleted only catalog CORTE/SPA (and their
-- appointment cascade). That work is now included in the canonical cleanup:
--
--   scripts/cleanup_keep_noah_ale_quintero.sql
--
-- which also wipes ALL appointments, keeps pet NOAH + client Ale Quintero,
-- and deletes CORTE/SPA.
--
-- Do not run this file. Use the canonical script instead:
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

\echo 'OBSOLETE: use scripts/cleanup_keep_noah_ale_quintero.sql instead. Aborting.'
\quit 1
