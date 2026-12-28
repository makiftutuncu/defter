CREATE TABLE accounts (
    id UUID PRIMARY KEY
);

CREATE TABLE sessions (
    token_digest VARCHAR(64) PRIMARY KEY CHECK (token_digest ~ '^[0-9a-f]{64}$'),
    account_id UUID NOT NULL REFERENCES accounts (id),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);
