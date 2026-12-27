package fr.rctarascon.platform.identity;

import fr.rctarascon.platform.shared.security.StaffAuthorization;
import fr.rctarascon.platform.members.api.MemberAccess;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class StaffAuthorizationService implements StaffAuthorization {
    private final AccountRolesRepository roles;
    private final UserAccountRepository accounts;
    private final MemberAccess members;

    StaffAuthorizationService(AccountRolesRepository roles, UserAccountRepository accounts, MemberAccess members) {
        this.roles=roles; this.accounts=accounts; this.members=members;
    }

    @Transactional(propagation=Propagation.MANDATORY)
    public void requireStaff(UUID accountId, boolean mutation) {
        if (mutation) roles.lockAdministrativeChanges();
        var account=accounts.findById(accountId).orElseThrow(() -> new AccessDeniedException("Access denied"));
        if (!account.canSignIn() || !members.state(account.memberId()).verified()
                || roles.administrativeRoles(accountId).isEmpty()) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
