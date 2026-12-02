-- One-shot indexes for common list/filter paths (Agenda, admissions, sessions, discharges).
-- No Flyway: apply manually against the target DB. Safe to re-run (IF NOT EXISTS).
--
--   psql "$DATABASE_URL" -f scripts/add_list_indexes.sql

-- Appointments: agenda date range + status filter
CREATE INDEX IF NOT EXISTS idx_appointment_scheduled_date_status
    ON business.appointment (scheduled_date, status_id);

CREATE INDEX IF NOT EXISTS idx_appointment_status
    ON business.appointment (status_id);

CREATE INDEX IF NOT EXISTS idx_appointment_pet
    ON business.appointment (pet_id);

CREATE INDEX IF NOT EXISTS idx_appointment_client
    ON business.appointment (client_id);

-- Admissions (business.intake)
CREATE INDEX IF NOT EXISTS idx_intake_status
    ON business.intake (status_id);

CREATE INDEX IF NOT EXISTS idx_intake_pet
    ON business.intake (pet_id);

CREATE INDEX IF NOT EXISTS idx_intake_appointment
    ON business.intake (appointment_id);

-- Grooming sessions (business.attention)
CREATE INDEX IF NOT EXISTS idx_attention_status
    ON business.attention (status_id);

CREATE INDEX IF NOT EXISTS idx_attention_pet
    ON business.attention (pet_id);

CREATE INDEX IF NOT EXISTS idx_attention_appointment
    ON business.attention (appointment_id);

CREATE INDEX IF NOT EXISTS idx_attention_intake
    ON business.attention (intake_id);

-- Discharges
CREATE INDEX IF NOT EXISTS idx_discharge_status
    ON business.discharge (status_id);

CREATE INDEX IF NOT EXISTS idx_discharge_pet
    ON business.discharge (pet_id);

CREATE INDEX IF NOT EXISTS idx_discharge_attention
    ON business.discharge (attention_id);
