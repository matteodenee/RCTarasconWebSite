package fr.rctarascon.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RegistrationRateLimitFilterTests {

    @Test void administrativePasswordAttemptsShareOneBoundAcrossTargetsAndActions() throws Exception {
        var filter = new RegistrationRateLimitFilter(2, Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC));
        for (int attempt = 0; attempt < 3; attempt++) {
            var request = new MockHttpServletRequest(attempt == 1 ? "POST" : "PUT",
                "/api/v1/admin/accounts/" + java.util.UUID.randomUUID() + (attempt == 1 ? "/disable" : "/roles"));
            request.setRemoteAddr("192.0.2.12");
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(attempt < 2 ? 200 : 429);
        }
    }

    @Test
    void loginAttemptsAreAlsoBounded() throws Exception {
        var filter = new RegistrationRateLimitFilter(
                2, Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC));
        for (int attempt = 0; attempt < 3; attempt++) {
            var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            request.setRemoteAddr("192.0.2.11");
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(attempt < 2 ? 200 : 429);
        }
    }

    @Test
    void rejectsExcessiveRegistrationAttemptsFromTheSameAddress() throws Exception {
        var filter = new RegistrationRateLimitFilter(
                2, Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC));

        assertThat(perform(filter).getStatus()).isEqualTo(200);
        assertThat(perform(filter).getStatus()).isEqualTo(200);
        var rejected = perform(filter);

        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("60");
        assertThat(rejected.getContentAsString()).contains("Too many requests");
    }

    private MockHttpServletResponse perform(RegistrationRateLimitFilter filter) throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/register");
        request.setRemoteAddr("192.0.2.10");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
