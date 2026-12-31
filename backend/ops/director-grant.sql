-- Run only through director-access.psql in an explicit transaction, never as a migration.
DO $operation$
DECLARE
    target UUID := current_setting('rct.target_account')::UUID;
    operation_mode TEXT := current_setting('rct.operation_mode');
    approval_reference TEXT := current_setting('rct.approval_reference');
    director_role UUID;
    previous_roles JSONB;
    next_roles JSONB;
    event_details JSONB;
    operation_time TIMESTAMPTZ := clock_timestamp();
BEGIN
    IF operation_mode NOT IN ('bootstrap', 'recovery')
       OR approval_reference !~ '^[A-Za-z0-9][A-Za-z0-9._/-]{2,99}$'
       OR current_setting('rct.confirmation') <> 'GRANT DIRECTOR' THEN
        RAISE EXCEPTION 'Explicit mode, approval reference and confirmation are required';
    END IF;

    -- Same serialization point as AdministrativeRolesService, acquired before account reads.
    SELECT id INTO STRICT director_role FROM role WHERE code = 'DIRECTOR' FOR UPDATE;
    PERFORM a.id FROM user_account a JOIN member m ON m.id = a.member_id
        WHERE a.id = target AND a.enabled AND a.email_verified_at IS NOT NULL
          AND m.status = 'ACTIVE' AND m.validation_status = 'VERIFIED'
        FOR UPDATE OF a, m;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Target must already be enabled, email verified and member ACTIVE/VERIFIED';
    END IF;
    IF EXISTS (SELECT 1 FROM account_role WHERE account_id = target AND role_id = director_role) THEN
        RETURN; -- No duplicate assignment, audit or notification.
    END IF;
    IF operation_mode = 'bootstrap' AND EXISTS (
        SELECT 1 FROM account_role ar JOIN user_account a ON a.id = ar.account_id
        JOIN member m ON m.id = a.member_id WHERE ar.role_id = director_role
          AND a.enabled AND a.email_verified_at IS NOT NULL
          AND m.status = 'ACTIVE' AND m.validation_status = 'VERIFIED'
    ) THEN
        RAISE EXCEPTION 'An active director already exists; use the application or approved recovery';
    END IF;

    SELECT coalesce(jsonb_agg(r.code ORDER BY r.code), '[]'::jsonb) INTO previous_roles
        FROM account_role ar JOIN role r ON r.id = ar.role_id
        WHERE ar.account_id = target AND r.code IN ('SECRETARY', 'DIRECTOR');
    INSERT INTO account_role(account_id, role_id, granted_at, granted_by)
        VALUES (target, director_role, operation_time, NULL);
    SELECT jsonb_agg(r.code ORDER BY r.code) INTO next_roles
        FROM account_role ar JOIN role r ON r.id = ar.role_id
        WHERE ar.account_id = target AND r.code IN ('SECRETARY', 'DIRECTOR');
    event_details := jsonb_build_object('previousRoles', previous_roles, 'roles', next_roles,
        'technicalOperation', operation_mode, 'approvalReference', approval_reference,
        'databaseOperator', session_user);
    INSERT INTO audit_log(id, actor_account_id, action, resource_type, resource_id, details, occurred_at)
        VALUES (gen_random_uuid(), NULL, 'identity.roles.changed', 'user_account', target, event_details, operation_time);
    -- Notify the target and all existing directors; the operator is recorded, never impersonated.
    INSERT INTO outbox_event(id, event_type, aggregate_type, aggregate_id, payload, occurred_at, next_attempt_at)
        SELECT gen_random_uuid(), 'identity.administrative-access.changed', 'user_account', target,
            jsonb_build_object('recipientAccountId', ar.account_id, 'targetAccountId', target,
                'action', 'identity.roles.changed', 'details', event_details), operation_time, operation_time
        FROM account_role ar WHERE ar.role_id = director_role;
END
$operation$;
