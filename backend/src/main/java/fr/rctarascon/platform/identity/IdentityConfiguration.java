package fr.rctarascon.platform.identity;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
class IdentityConfiguration {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    VerificationMessageSender unavailableVerificationMessageSender() {
        return new VerificationMessageSender() {
            @Override
            public void sendVerification(String email, String rawToken) {
                throw new VerificationDeliveryException("Verification email delivery is not configured");
            }

            @Override
            public void sendClubAssistance(String email) {
                throw new VerificationDeliveryException("Club assistance email delivery is not configured");
            }
        };
    }
}
