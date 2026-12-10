CREATE TABLE outbox_event (
    id UUID PRIMARY KEY,
    event_type VARCHAR(160) NOT NULL,
    aggregate_type VARCHAR(120) NOT NULL,
    aggregate_id UUID NOT NULL,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ,
    last_error VARCHAR(1000),
    CONSTRAINT chk_outbox_event_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'PROCESSED', 'FAILED')),
    CONSTRAINT chk_outbox_event_attempt_count
        CHECK (attempt_count >= 0),
    CONSTRAINT chk_outbox_event_processed_at
        CHECK ((status = 'PROCESSED' AND processed_at IS NOT NULL) OR status <> 'PROCESSED')
);

CREATE INDEX idx_outbox_event_pending
    ON outbox_event (next_attempt_at, occurred_at)
    WHERE status IN ('PENDING', 'FAILED');

CREATE INDEX idx_outbox_event_aggregate
    ON outbox_event (aggregate_type, aggregate_id, occurred_at);

CREATE TABLE audit_log (
    id UUID PRIMARY KEY,
    actor_account_id UUID,
    action VARCHAR(160) NOT NULL,
    resource_type VARCHAR(120) NOT NULL,
    resource_id UUID NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::JSONB,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_audit_log_resource
    ON audit_log (resource_type, resource_id, occurred_at DESC);

CREATE INDEX idx_audit_log_actor
    ON audit_log (actor_account_id, occurred_at DESC)
    WHERE actor_account_id IS NOT NULL;
