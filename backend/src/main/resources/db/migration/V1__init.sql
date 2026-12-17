-- V1: initial schema for the WiFi Hotspot Management System.
-- Money is stored as whole Tanzanian shillings (TZS has no cents in practice).
-- All timestamps are TIMESTAMPTZ (stored in UTC).

-- Packages that customers can buy (e.g. 6 hours for TZS 500).
CREATE TABLE packages (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name             VARCHAR(50)  NOT NULL UNIQUE,
    duration_minutes INTEGER      NOT NULL CHECK (duration_minutes > 0),
    price_tzs        INTEGER      NOT NULL CHECK (price_tzs >= 0),
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- A customer is identified only by phone number (no passwords).
CREATE TABLE customers (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    phone      VARCHAR(20) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- A device is identified by MAC address, stored upper case as AA:BB:CC:DD:EE:FF.
CREATE TABLE devices (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    mac         CHAR(17)    NOT NULL UNIQUE
                CHECK (mac ~ '^([0-9A-F]{2}:){5}[0-9A-F]{2}$'),
    customer_id BIGINT      REFERENCES customers (id),
    first_seen  TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen   TIMESTAMPTZ NOT NULL DEFAULT now(),
    blocked     BOOLEAN     NOT NULL DEFAULT FALSE
);

-- One row per purchase attempt. transaction_id is the mobile-money ID from the
-- provider; it is NULL until confirmed and UNIQUE so a repeated webhook
-- cannot confirm (and create a session for) the same payment twice.
CREATE TABLE payments (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id    BIGINT      NOT NULL REFERENCES customers (id),
    package_id     BIGINT      NOT NULL REFERENCES packages (id),
    device_id      BIGINT      NOT NULL REFERENCES devices (id),
    amount_tzs     INTEGER     NOT NULL CHECK (amount_tzs >= 0),
    provider       VARCHAR(30) NOT NULL,
    provider_ref   VARCHAR(100),
    transaction_id VARCHAR(100) UNIQUE,
    status         VARCHAR(10) NOT NULL DEFAULT 'PENDING'
                   CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'EXPIRED')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    confirmed_at   TIMESTAMPTZ
);

-- Internet access. payment_id is NULL for free time granted by the admin,
-- and UNIQUE so one payment can never produce two sessions.
CREATE TABLE sessions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id BIGINT      UNIQUE REFERENCES payments (id),
    device_id  BIGINT      NOT NULL REFERENCES devices (id),
    starts_at  TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    status     VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
               CHECK (status IN ('ACTIVE', 'EXPIRED', 'REVOKED')),
    bytes_in   BIGINT      NOT NULL DEFAULT 0 CHECK (bytes_in >= 0),
    bytes_out  BIGINT      NOT NULL DEFAULT 0 CHECK (bytes_out >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (expires_at > starts_at)
);

-- Commands the gateway agent pulls and runs with ndsctl.
-- AUTH needs a number of minutes; DEAUTH does not.
CREATE TABLE gateway_commands (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type        VARCHAR(10) NOT NULL CHECK (type IN ('AUTH', 'DEAUTH')),
    mac         CHAR(17)    NOT NULL
                CHECK (mac ~ '^([0-9A-F]{2}:){5}[0-9A-F]{2}$'),
    minutes     INTEGER     CHECK (minutes > 0),
    status      VARCHAR(10) NOT NULL DEFAULT 'QUEUED'
                CHECK (status IN ('QUEUED', 'DONE', 'FAILED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    executed_at TIMESTAMPTZ,
    CHECK (type = 'DEAUTH' OR minutes IS NOT NULL)
);

-- Audit log of everything that happens to a session.
CREATE TABLE session_events (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id BIGINT      NOT NULL REFERENCES sessions (id),
    type       VARCHAR(10) NOT NULL
               CHECK (type IN ('CREATED', 'EXTENDED', 'MOVED', 'EXPIRED', 'REVOKED')),
    detail     JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Dashboard login accounts (one owner to start). Password is a BCrypt hash.
CREATE TABLE admin_users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'OWNER'
                  CHECK (role IN ('OWNER', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- A device can hold at most one ACTIVE session at a time.
CREATE UNIQUE INDEX ux_sessions_one_active_per_device
    ON sessions (device_id) WHERE status = 'ACTIVE';

-- Expiry job: WHERE status = 'ACTIVE' AND expires_at <= now().
CREATE INDEX ix_sessions_status_expires_at ON sessions (status, expires_at);

-- Admin dashboard and the pending-payment checker.
CREATE INDEX ix_payments_status_created_at ON payments (status, created_at);

-- Gateway agent: oldest QUEUED commands first.
CREATE INDEX ix_gateway_commands_status_created_at ON gateway_commands (status, created_at);

-- Foreign-key lookups (Postgres does not index FK columns automatically).
CREATE INDEX ix_devices_customer_id       ON devices (customer_id);
CREATE INDEX ix_payments_customer_id      ON payments (customer_id);
CREATE INDEX ix_payments_device_id        ON payments (device_id);
CREATE INDEX ix_sessions_device_id        ON sessions (device_id);
CREATE INDEX ix_session_events_session_id ON session_events (session_id);
