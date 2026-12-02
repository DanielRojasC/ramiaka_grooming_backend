-- =============================================================================
-- RAMIAKA — seed manual de smoke para schema config (NO es migración Flyway)
-- ADR 0004: BD existente como fuente de verdad; este script es solo local.
--
-- Objetivo: catálogos mínimos para probar registro, ingreso (admission) y
-- catálogos / service offerings. Idempotente (ON CONFLICT / NOT EXISTS).
--
-- Cómo ejecutar (desde ramiaka_grooming_backend/, con .env cargado):
--
--   set -a && source .env && set +a
--   # DB_URL=jdbc:postgresql://HOST:PORT/DB
--   PGPASSWORD="$DB_PASSWORD" psql \
--     -h "$(echo "$DB_URL" | sed -E 's|jdbc:postgresql://([^:/]+).*|\1|')" \
--     -p "$(echo "$DB_URL" | sed -E 's|.*:([0-9]+)/.*|\1|')" \
--     -U "$DB_USERNAME" \
--     -d "$(echo "$DB_URL" | sed -E 's|.*/([^/?]+).*|\1|')" \
--     -f scripts/seed_config_smoke.sql
--
-- Ejemplo local típico:
--   PGPASSWORD=1234567 psql -h 127.0.0.1 -p 5432 -U postgres -d ramiaka_db \
--     -f scripts/seed_config_smoke.sql
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- document_type (registro de cliente / auth bootstrap)
-- -----------------------------------------------------------------------------
INSERT INTO config.document_type (code, name, active)
VALUES
    ('CC', 'Cédula de ciudadanía', true),
    ('CE', 'Cédula de extranjería', true),
    ('TI', 'Tarjeta de identidad', true),
    ('NIT', 'NIT', true),
    ('PP', 'Pasaporte', true),
    ('RC', 'Registro civil', true),
    ('OTRO', 'Otro', true)
ON CONFLICT (code) DO NOTHING;

-- -----------------------------------------------------------------------------
-- specie + breeds (pocas razas; no volcar catálogo completo)
-- -----------------------------------------------------------------------------
INSERT INTO config.specie (code, name, active)
VALUES
    ('DOG', 'Perro', true),
    ('CAT', 'Gato', true)
ON CONFLICT (code) DO NOTHING;

INSERT INTO config.breeds (specie_id, name, active)
SELECT s.id, v.name, true
FROM (
    VALUES
        ('DOG', 'Mestizo'),
        ('DOG', 'Labrador Retriever'),
        ('DOG', 'Poodle'),
        ('DOG', 'French Bulldog'),
        ('DOG', 'Schnauzer'),
        ('CAT', 'Mestizo'),
        ('CAT', 'Persa'),
        ('CAT', 'Siamés')
) AS v(specie_code, name)
JOIN config.specie s ON s.code = v.specie_code
WHERE NOT EXISTS (
    SELECT 1
    FROM config.breeds b
    WHERE b.specie_id = s.id
      AND b.name = v.name
);

-- -----------------------------------------------------------------------------
-- Pet attribute catalogs
-- -----------------------------------------------------------------------------
INSERT INTO config.sex (name, active)
VALUES
    ('MACHO', true),
    ('HEMBRA', true),
    ('DESCONOCIDO', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.size (name, active)
VALUES
    ('PEQUEÑO', true),
    ('MEDIANO', true),
    ('GRANDE', true),
    ('GIGANTE', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.coat_type (name, active)
VALUES
    ('CORTO', true),
    ('MEDIO', true),
    ('LARGO', true),
    ('RIZADO', true),
    ('DOBLE CAPA', true),
    ('SIN PELO', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.age_unit (name, active)
VALUES
    ('MESES', true),
    ('AÑOS', true)
ON CONFLICT (name) DO NOTHING;

-- -----------------------------------------------------------------------------
-- Admission / session / scheduling statuses & triage
-- (nombres exactos usados por el código: SIN INICIAR, EN PROGRESO, FINALIZADO, APTO)
-- -----------------------------------------------------------------------------
INSERT INTO config.status (name, active)
VALUES
    ('SIN INICIAR', true),
    ('EN PROGRESO', true),
    ('FINALIZADO', true),
    ('CANCELADO', true),
    ('NO ASISTIÓ', true),
    ('ELIMINADO', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.triage_decision (name, active)
VALUES
    ('APTO', true),
    ('APTO CON RESTRICCIONES', true),
    ('NO APTO', true)
ON CONFLICT (name) DO NOTHING;

-- -----------------------------------------------------------------------------
-- Secondary catalogs (smoke-friendly handfuls)
-- -----------------------------------------------------------------------------
INSERT INTO config.photo_type (name, active)
VALUES
    ('ANTES', true),
    ('DURANTE', true),
    ('DESPUES', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.cancellation_reason (name, active)
VALUES
    ('CLIENTE CANCELÓ', true),
    ('NO HABÍA NADIE EN CASA', true),
    ('NO CONTESTARON', true),
    ('REAGENDARON', true),
    ('CLIMA', true),
    ('OTRO', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.care_recommendation (name, active)
VALUES
    ('CEPILLAR 2-3 VECES POR SEMANA', true),
    ('PRÓXIMO BAÑO EN 3 SEMANAS', true),
    ('PRÓXIMO BAÑO EN 4 SEMANAS', true),
    ('REVISAR OIDOS', true),
    ('EVITAR NUDOS EN ZONAS SENSIBLES', true),
    ('NO MOJAR EN 24 HORAS', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.incident_type (name, active)
VALUES
    ('CORTE LEVE', true),
    ('IRRITACIÓN DE PIEL', true),
    ('REACCIÓN A PRODUCTO', true),
    ('NUDO IMPOSIBLE', true),
    ('COMPORTAMIENTO AGRESIVO', true),
    ('INTENTO DE ESCAPE', true),
    ('OTRO', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO config.inventory_unit (name, active)
VALUES
    ('ML', true),
    ('L', true),
    ('UNIDAD', true),
    ('CAJA', true)
ON CONFLICT (name) DO NOTHING;

-- -----------------------------------------------------------------------------
-- Service offerings: categories + steps
-- Categorías 1–3 (BAÑO / CORTE / BAÑO Y CORTE) suelen usarse en walk-in.
-- Categorías 4–6 suelen venir sin steps → se rellenan aquí.
-- -----------------------------------------------------------------------------
INSERT INTO config.service_category (name, active)
VALUES
    ('BAÑO', true),
    ('CORTE', true),
    ('BAÑO Y CORTE', true),
    ('DESLANADO', true),
    ('UÑAS Y OIDOS', true),
    ('SPA', true)
ON CONFLICT (name) DO NOTHING;

-- Steps for BAÑO (walk-in típico)
INSERT INTO config.service_step (service_category_id, name, active)
SELECT sc.id, v.step_name, true
FROM config.service_category sc
CROSS JOIN (
    VALUES
        ('PREPARACIÓN'),
        ('BAÑO'),
        ('SECADO'),
        ('OIDOS'),
        ('UÑAS'),
        ('REVISIÓN FINAL')
) AS v(step_name)
WHERE sc.name = 'BAÑO'
  AND NOT EXISTS (
      SELECT 1
      FROM config.service_step ss
      WHERE ss.service_category_id = sc.id
        AND ss.name = v.step_name
  );

-- Steps for CORTE
INSERT INTO config.service_step (service_category_id, name, active)
SELECT sc.id, v.step_name, true
FROM config.service_category sc
CROSS JOIN (
    VALUES
        ('PREPARACIÓN'),
        ('CEPILLADO'),
        ('CORTE'),
        ('ACABADO'),
        ('REVISIÓN FINAL')
) AS v(step_name)
WHERE sc.name = 'CORTE'
  AND NOT EXISTS (
      SELECT 1
      FROM config.service_step ss
      WHERE ss.service_category_id = sc.id
        AND ss.name = v.step_name
  );

-- Steps for BAÑO Y CORTE (walk-in típico)
INSERT INTO config.service_step (service_category_id, name, active)
SELECT sc.id, v.step_name, true
FROM config.service_category sc
CROSS JOIN (
    VALUES
        ('PREPARACIÓN'),
        ('CEPILLADO'),
        ('CORTE'),
        ('ACABADO'),
        ('REVISIÓN FINAL')
) AS v(step_name)
WHERE sc.name = 'BAÑO Y CORTE'
  AND NOT EXISTS (
      SELECT 1
      FROM config.service_step ss
      WHERE ss.service_category_id = sc.id
        AND ss.name = v.step_name
  );

-- Steps for DESLANADO (gap frecuente: 0 steps)
INSERT INTO config.service_step (service_category_id, name, active)
SELECT sc.id, v.step_name, true
FROM config.service_category sc
CROSS JOIN (
    VALUES
        ('PREPARACIÓN'),
        ('CEPILLADO'),
        ('DESLANADO'),
        ('SECADO'),
        ('REVISIÓN FINAL')
) AS v(step_name)
WHERE sc.name = 'DESLANADO'
  AND NOT EXISTS (
      SELECT 1
      FROM config.service_step ss
      WHERE ss.service_category_id = sc.id
        AND ss.name = v.step_name
  );

-- Steps for UÑAS Y OIDOS (gap frecuente: 0 steps)
INSERT INTO config.service_step (service_category_id, name, active)
SELECT sc.id, v.step_name, true
FROM config.service_category sc
CROSS JOIN (
    VALUES
        ('PREPARACIÓN'),
        ('UÑAS'),
        ('OIDOS'),
        ('REVISIÓN FINAL')
) AS v(step_name)
WHERE sc.name = 'UÑAS Y OIDOS'
  AND NOT EXISTS (
      SELECT 1
      FROM config.service_step ss
      WHERE ss.service_category_id = sc.id
        AND ss.name = v.step_name
  );

-- Steps for SPA (gap frecuente: 0 steps)
INSERT INTO config.service_step (service_category_id, name, active)
SELECT sc.id, v.step_name, true
FROM config.service_category sc
CROSS JOIN (
    VALUES
        ('PREPARACIÓN'),
        ('BAÑO'),
        ('MASCARILLA'),
        ('SECADO'),
        ('ACABADO'),
        ('REVISIÓN FINAL')
) AS v(step_name)
WHERE sc.name = 'SPA'
  AND NOT EXISTS (
      SELECT 1
      FROM config.service_step ss
      WHERE ss.service_category_id = sc.id
        AND ss.name = v.step_name
  );

COMMIT;

-- -----------------------------------------------------------------------------
-- Verificación rápida (conteos post-seed)
-- -----------------------------------------------------------------------------
SELECT sc.id,
       sc.name AS category,
       count(ss.id) AS steps,
       count(ss.id) FILTER (WHERE ss.active) AS active_steps
FROM config.service_category sc
LEFT JOIN config.service_step ss ON ss.service_category_id = sc.id
GROUP BY sc.id, sc.name
ORDER BY sc.id;
