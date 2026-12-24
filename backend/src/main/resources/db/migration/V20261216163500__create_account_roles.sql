CREATE TABLE role (
    id UUID PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    label VARCHAR(100) NOT NULL
);

INSERT INTO role (id, code, label) VALUES
    ('c2f00000-0000-4000-8000-000000000001', 'USER', 'Utilisateur'),
    ('c2f00000-0000-4000-8000-000000000002', 'SECRETARY', 'Secrétaire'),
    ('c2f00000-0000-4000-8000-000000000003', 'DIRECTOR', 'Directeur');

CREATE TABLE account_role (
    account_id UUID NOT NULL REFERENCES user_account(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES role(id),
    granted_at TIMESTAMPTZ NOT NULL,
    granted_by UUID REFERENCES user_account(id),
    PRIMARY KEY (account_id, role_id)
);

CREATE INDEX idx_account_role_role ON account_role(role_id);
