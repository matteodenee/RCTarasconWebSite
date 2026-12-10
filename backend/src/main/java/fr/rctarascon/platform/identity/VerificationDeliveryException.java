package fr.rctarascon.platform.identity;

public final class VerificationDeliveryException extends RuntimeException {

    public VerificationDeliveryException(String message) {
        super(message);
    }

    public VerificationDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
