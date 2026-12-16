package fr.rctarascon.platform.identity;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    @Bean
    CookieCsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    SecurityFilterChain applicationSecurity(HttpSecurity http, CookieCsrfTokenRepository csrfRepository,
            AccountSessions accounts) throws Exception {

        return http
                .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository))
                .addFilterAfter(new AccountSessionFilter(accounts),
                        org.springframework.security.web.context.SecurityContextHolderFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/health/**",
                                "/api/v1/seasons/current",
                                "/api/v1/teams",
                                "/api/v1/seasons/*/teams",
                                "/api/v1/public/site",
                                "/api/v1/public/news",
                                "/api/v1/public/news/*",
                                "/api/v1/public/partners")
                        .permitAll()
                        .requestMatchers(
                                "/api/v1/auth/csrf",
                                "/api/v1/auth/login",
                                "/api/v1/auth/register",
                                "/api/v1/auth/email-verification/confirm",
                                "/api/v1/auth/account-activation/confirm")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()
                        .anyRequest()
                        .hasAnyRole("USER", "SECRETARY", "DIRECTOR"))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.logoutUrl("/api/v1/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        (request, response, exception) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .build();
    }
}
