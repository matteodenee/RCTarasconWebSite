package fr.rctarascon.platform.identity;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/** Refresh permissions before authorization; never trust stale session authorities. */
class AccountSessionFilter extends OncePerRequestFilter {
    static final String SUMMARY = AccountSessionFilter.class.getName() + ".summary";
    private final AccountSessions accounts;
    AccountSessionFilter(AccountSessions accounts) { this.accounts = accounts; }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            try {
                var summary = accounts.summary(principal.accountId());
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(accounts.authentication(summary));
                SecurityContextHolder.setContext(context);
                request.setAttribute(SUMMARY, summary);
            } catch (AuthenticationException invalid) {
                new SecurityContextLogoutHandler().logout(request, response, authentication);
            }
        }
        chain.doFilter(request, response);
    }
}
