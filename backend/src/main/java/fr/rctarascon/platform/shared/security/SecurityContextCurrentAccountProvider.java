package fr.rctarascon.platform.shared.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityContextCurrentAccountProvider implements CurrentAccountProvider {

    @Override
    public Optional<UUID> currentAccountId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication.getPrincipal() instanceof AuthenticatedAccount account) {
            return Optional.ofNullable(account.accountId());
        }
        return Optional.empty();
    }
}
