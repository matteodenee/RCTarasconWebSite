package fr.rctarascon.platform.organization.internal.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

final class OrganizationWebSecurity {

    private OrganizationWebSecurity() {
    }

    static boolean isSecretaryOrDirector(Authentication authentication) {
        return hasAnyAuthority(authentication, "ROLE_SECRETARY", "ROLE_DIRECTOR");
    }

    static boolean isDirector(Authentication authentication) {
        return hasAnyAuthority(authentication, "ROLE_DIRECTOR");
    }

    private static boolean hasAnyAuthority(Authentication authentication, String... authorities) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        for (GrantedAuthority granted : authentication.getAuthorities()) {
            String role = granted.getAuthority();
            for (String expected : authorities) {
                if (expected.equals(role)) {
                    return true;
                }
            }
        }
        return false;
    }
}
