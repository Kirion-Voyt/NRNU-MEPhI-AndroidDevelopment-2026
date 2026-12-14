BEGIN;
CREATE TABLE auth_accounts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login text NOT NULL UNIQUE,
    password_hash text NOT NULL
);
CREATE TABLE auth_sessions (
    id uuid PRIMARY KEY,
    account_id bigint NOT NULL REFERENCES auth_accounts(id) ON DELETE CASCADE,
    revoked_at timestamptz
);
CREATE TABLE auth_refresh_tokens (
    token_hash text PRIMARY KEY,
    session_id uuid NOT NULL REFERENCES auth_sessions(id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL,
    used_at timestamptz
);
CREATE INDEX auth_refresh_tokens_session_idx ON auth_refresh_tokens(session_id);
COMMIT;
