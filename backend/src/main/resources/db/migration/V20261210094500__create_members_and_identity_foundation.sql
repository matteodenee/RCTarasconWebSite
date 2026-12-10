CREATE TABLE member (
    id UUID PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    normalized_first_name VARCHAR(100) NOT NULL,
    normalized_last_name VARCHAR(100) NOT NULL,
    birth_date DATE NOT NULL,
    email VARCHAR(255),
    status VARCHAR(20) NOT NULL,
    validation_status VARCHAR(20) NOT NULL,
    origin VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_member_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'ARCHIVED')),
    CONSTRAINT chk_member_validation_status CHECK (validation_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    CONSTRAINT chk_member_origin CHECK (origin IN ('SELF_SIGNUP', 'STAFF', 'IMPORT'))
);

CREATE INDEX idx_member_contact_email_normalized
    ON member (lower(email))
    WHERE email IS NOT NULL;

CREATE INDEX idx_member_identity_candidate
    ON member (normalized_last_name, normalized_first_name, birth_date);

CREATE TABLE user_account (
    id UUID PRIMARY KEY,
    member_id UUID NOT NULL UNIQUE REFERENCES member(id),
    email VARCHAR(255) NOT NULL,
    password_hash TEXT NOT NULL,
    email_verified_at TIMESTAMPTZ,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    last_login_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX uq_user_account_email_normalized ON user_account (lower(email));

CREATE TABLE auth_token (
    id UUID PRIMARY KEY,
    account_id UUID REFERENCES user_account(id) ON DELETE CASCADE,
    purpose VARCHAR(30) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_auth_token_purpose
        CHECK (purpose IN ('EMAIL_VERIFICATION', 'ACCOUNT_ACTIVATION', 'PASSWORD_RESET'))
);

CREATE INDEX idx_auth_token_account_purpose
    ON auth_token (account_id, purpose, created_at DESC);
