package fr.rctarascon.platform.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

class SecurityContextCurrentAccountProviderTests {

    private final SecurityContextCurrentAccountProvider provider = new SecurityContextCurrentAccountProvider();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsEmptyWhenUnauthenticatedOrGenericUserDetails() {
        assertThat(provider.currentAccountId()).isEmpty();

        UserDetails emailUser = User.withUsername("director@rctarascon.fr")
                .password("n/a")
                .roles("DIRECTOR")
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(emailUser, null, emailUser.getAuthorities()));
        assertThat(provider.currentAccountId()).isEmpty();

        // Even if username happens to look like a UUID, never parse getName() silently
        UserDetails uuidStringUser = User.withUsername(UUID.randomUUID().toString())
                .password("n/a")
                .roles("DIRECTOR")
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(uuidStringUser, null, uuidStringUser.getAuthorities()));
        assertThat(provider.currentAccountId()).isEmpty();
    }

    @Test
    void returnsTypedAccountIdWhenPrincipalImplementsAuthenticatedAccount() {
        UUID expectedAccountId = UUID.randomUUID();
        TestAccountPrincipal principal = new TestAccountPrincipal(expectedAccountId, "director@rctarascon.fr");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        assertThat(provider.currentAccountId()).contains(expectedAccountId);
    }

    private record TestAccountPrincipal(UUID accountId, String email)
            implements UserDetails, AuthenticatedAccount {

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            return List.of(new SimpleGrantedAuthority("ROLE_DIRECTOR"));
        }

        @Override
        public String getPassword() {
            return "n/a";
        }

        @Override
        public String getUsername() {
            return email;
        }
    }
}
