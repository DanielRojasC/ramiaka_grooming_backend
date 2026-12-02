-- Google Calendar sync (ADR 0017 / spec 2026-12-02-google-calendar-sync)
-- Run manually against ramiaka_db (no Flyway — ADR 0004).
-- Safe to re-run: uses IF NOT EXISTS.

BEGIN;

CREATE TABLE IF NOT EXISTS users.google_calendar_credential (
    user_id                    bigint PRIMARY KEY
        REFERENCES users."user" (id),
    refresh_token              text NOT NULL,
    access_token               text,
    access_token_expires_at    timestamptz,
    google_email               varchar(320),
    connected_at               timestamptz NOT NULL DEFAULT now(),
    updated_at                 timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE business.appointment
    ADD COLUMN IF NOT EXISTS google_calendar_event_id varchar(128);

COMMIT;
