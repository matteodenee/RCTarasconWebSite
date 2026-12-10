package fr.rctarascon.platform.identity;

public interface VerificationMessageSender {

    void sendVerification(String email, String rawToken);

    void sendClubAssistance(String email);
}
