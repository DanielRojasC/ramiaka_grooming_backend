-- RAMIAKA — backfill: citas con egreso DELIVERED (BD FINALIZADO) sin status COMPLETED
--
-- Qué hace:
--   Pasa business.appointment a config.status = FINALIZADO cuando existe un
--   business.discharge ligado con status FINALIZADO y la cita aún no lo está.
--
-- Idempotente. Sin Flyway (ADR 0004): ejecutar manualmente contra la BD local/prod.

BEGIN;

UPDATE business.appointment AS a
SET status_id = completed.id,
    updated_at = NOW()
FROM business.discharge AS d
JOIN config.status AS ds ON ds.id = d.status_id AND upper(ds.name) = 'FINALIZADO'
CROSS JOIN config.status AS completed
WHERE d.appointment_id = a.id
  AND upper(completed.name) = 'FINALIZADO'
  AND a.status_id <> completed.id;

-- Verificación
SELECT s.name AS appointment_status, COUNT(*) AS count
FROM business.appointment a
JOIN config.status s ON s.id = a.status_id
GROUP BY s.name
ORDER BY s.name;

COMMIT;
