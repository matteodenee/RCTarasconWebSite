package fr.rctarascon.platform.identity;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBean(JavaMailSender.class)
class SmtpVerificationMessageSender implements VerificationMessageSender {

    private final JavaMailSender mailSender;
    private final String frontendBaseUrl;
    private final String from;

    SmtpVerificationMessageSender(
            JavaMailSender mailSender,
            @Value("${app.frontend-base-url}") String frontendBaseUrl,
            @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.frontendBaseUrl = frontendBaseUrl;
        this.from = from;
    }

    @Override
    public void sendVerification(String email, String rawToken) {
        var encodedToken = URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        send(
                email,
                "Vérifiez votre adresse email — RC Tarascon",
                "Confirmez votre adresse email en ouvrant ce lien :\n\n"
                        + frontendBaseUrl + "/verification-email?token=" + encodedToken
                        + "\n\nCe lien est valable 24 heures et ne peut être utilisé qu’une fois.");
    }

    @Override
    public void sendClubAssistance(String email) {
        send(
                email,
                "Votre inscription RC Tarascon nécessite une vérification",
                "Une fiche membre susceptible de vous correspondre existe déjà. "
                        + "Pour votre sécurité, aucun rattachement automatique n’a été effectué. "
                        + "Contactez le secrétariat du club pour poursuivre l’activation.");
    }

    private void send(String recipient, String subject, String body) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new VerificationDeliveryException("Unable to deliver the verification message", exception);
        }
    }
}
