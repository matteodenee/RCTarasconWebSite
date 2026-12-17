package fr.rctarascon.platform.identity;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class AccountRolesRepository {
    private final JdbcTemplate jdbc;

    AccountRolesRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<String> administrativeRoles(UUID accountId) {
        return jdbc.queryForList("""
                SELECT r.code FROM account_role ar JOIN role r ON r.id = ar.role_id
                WHERE ar.account_id = ? AND r.code IN ('SECRETARY', 'DIRECTOR')
                ORDER BY r.code
                """, String.class, accountId);
    }

    void lockAdministrativeChanges() {
        // All role mutations and account disables take this lock before reading any account.
        jdbc.queryForObject("SELECT id FROM role WHERE code='DIRECTOR' FOR UPDATE", UUID.class);
    }

    List<UUID> directors() {
        return jdbc.queryForList("""
                SELECT ar.account_id FROM account_role ar JOIN role r ON r.id=ar.role_id
                WHERE r.code='DIRECTOR'
                """, UUID.class);
    }

    void replace(UUID accountId, java.util.Set<String> roles, UUID actor, java.time.Instant now) {
        jdbc.update("""
                DELETE FROM account_role WHERE account_id=?
                AND role_id IN (SELECT id FROM role WHERE code IN ('SECRETARY', 'DIRECTOR'))
                """, accountId);
        for (String code : roles) {
            jdbc.update("""
                    INSERT INTO account_role (account_id, role_id, granted_at, granted_by)
                    SELECT ?, id, ?, ? FROM role WHERE code=?
                    """, accountId, java.sql.Timestamp.from(now), actor, code);
        }
    }
}
