package fr.rctarascon.platform.identity;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class RegistrationRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_SECONDS = 60;

    private final int requestsPerMinute;
    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    RegistrationRateLimitFilter(
            @Value("${app.auth.registration-requests-per-minute:5}") int requestsPerMinute,
            Clock clock) {
        if (requestsPerMinute < 1) {
            throw new IllegalArgumentException("Registration rate limit must be positive");
        }
        this.requestsPerMinute = requestsPerMinute;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (administrativeConfirmation(request)) return false;
        return !"POST".equals(request.getMethod())
                || !("/api/v1/auth/register".equals(request.getRequestURI())
                    || "/api/v1/auth/login".equals(request.getRequestURI()));
    }

    private boolean administrativeConfirmation(HttpServletRequest request) {
        return ("PUT".equals(request.getMethod()) || "POST".equals(request.getMethod()))
                && request.getRequestURI().startsWith("/api/v1/admin/accounts/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        var now = clock.instant();
        var scope = administrativeConfirmation(request) ? "administrative-confirmation" : request.getRequestURI();
        var window = windows.compute(scope + "|" + request.getRemoteAddr(), (ignored, current) ->
                current == null || !current.startedAt().plusSeconds(WINDOW_SECONDS).isAfter(now)
                        ? new Window(now, 1)
                        : new Window(current.startedAt(), current.count() + 1));
        if (window.count() > requestsPerMinute) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(Math.max(
                    1, window.startedAt().plusSeconds(WINDOW_SECONDS).getEpochSecond() - now.getEpochSecond())));
            response.getWriter().write("{\"title\":\"Too many requests\",\"status\":429}");
            return;
        }
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(entry ->
                    !entry.getValue().startedAt().plusSeconds(WINDOW_SECONDS).isAfter(now));
        }
        filterChain.doFilter(request, response);
    }

    private record Window(Instant startedAt, int count) {}
}
