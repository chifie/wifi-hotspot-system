-- V4: a second payment on the same device extends the running session, so each
-- payment records which session its time went to (needed by "I already paid").
ALTER TABLE payments ADD COLUMN session_id BIGINT REFERENCES sessions (id);
CREATE INDEX ix_payments_session_id ON payments (session_id);

-- The router's byte counters restart from zero after a reboot. Remembering the
-- last value lets us add only what is new to bytes_in and bytes_out.
ALTER TABLE sessions
    ADD COLUMN last_counter_in  BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN last_counter_out BIGINT NOT NULL DEFAULT 0;
