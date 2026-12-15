package fr.rctarascon.platform.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
class SessionAuthController {
    private final AccountSessions accounts;
    private final CookieCsrfTokenRepository csrf;
    SessionAuthController(AccountSessions accounts, CookieCsrfTokenRepository csrf) {
        this.accounts = accounts;
        this.csrf = csrf;
    }

    @PostMapping("/login")
    ResponseEntity<Void> login(@Valid @RequestBody Credentials credentials,
            HttpServletRequest request, HttpServletResponse response) {
        try {
            var id = accounts.signIn(credentials.email(), credentials.password());
            var authentication = accounts.authentication(accounts.summary(id));
            new ChangeSessionIdAuthenticationStrategy().onAuthentication(authentication, request, response);
            new CsrfAuthenticationStrategy(csrf).onAuthentication(authentication, request, response);
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            new HttpSessionSecurityContextRepository().saveContext(context, request, response);
            return ResponseEntity.noContent().build();
        } catch (AuthenticationException rejected) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @GetMapping("/me")
    ResponseEntity<AccountSessions.Summary> me(HttpServletRequest request) {
        var summary = request.getAttribute(AccountSessionFilter.SUMMARY);
        if (!(summary instanceof AccountSessions.Summary account)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(account);
    }

    record Credentials(@NotBlank @Email @Size(max = 255) String email,
                       @NotBlank @Size(max = 128) String password) {}
}
