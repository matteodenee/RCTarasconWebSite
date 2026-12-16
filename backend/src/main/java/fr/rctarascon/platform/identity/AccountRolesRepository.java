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
}
