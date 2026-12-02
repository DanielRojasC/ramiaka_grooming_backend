-- One-shot: soft-void status for appointments (ADR 0018).
-- API AppointmentStatus.VOIDED ↔ config.status.name = ELIMINADO
-- Safe to re-run (ON CONFLICT DO NOTHING).

INSERT INTO config.status (name, active)
VALUES ('ELIMINADO', true)
ON CONFLICT (name) DO NOTHING;
