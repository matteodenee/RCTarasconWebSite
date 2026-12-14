package fr.rctarascon.platform.notifications;

import fr.rctarascon.platform.notifications.api.OutboxMessageHandler;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(name = "app.notifications.delivery-enabled", havingValue = "true", matchIfMissing = true)
class OutboxEmailDelivery {

    private final OutboxStore store;
    private final ObjectMapper objectMapper;
    private final List<OutboxMessageHandler> handlers;
    private final JavaMailSender mailSender;
    private final String from;

    OutboxEmailDelivery(
            OutboxStore store,
            ObjectMapper objectMapper,
            List<OutboxMessageHandler> handlers,
            JavaMailSender mailSender,
            @org.springframework.beans.factory.annotation.Value("${app.mail.from}") String from) {
        this.store = store;
        this.objectMapper = objectMapper;
        this.handlers = handlers;
        this.mailSender = mailSender;
        this.from = from;
    }

    @Scheduled(fixedDelayString = "${app.notifications.delivery-delay-ms:1000}")
    void deliverNext() {
        store.claimNext().ifPresent(claimed -> {
            try {
                var handler = handlers.stream()
                        .filter(candidate -> candidate.supports(claimed.eventType()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "No outbox handler for " + claimed.eventType()));
                Map<String, Object> payload = objectMapper.readValue(
                        claimed.payload(), new TypeReference<>() {});
                var email = handler.prepare(claimed.eventType(), payload);
                var message = new SimpleMailMessage();
                message.setFrom(from);
                message.setTo(email.recipient());
                message.setSubject(email.subject());
                message.setText(email.body());
                mailSender.send(message);
                store.markProcessed(claimed.id());
            } catch (Exception exception) {
                store.markFailed(claimed.id(), claimed.attemptCount(), exception.getClass().getSimpleName());
            }
        });
    }
}
