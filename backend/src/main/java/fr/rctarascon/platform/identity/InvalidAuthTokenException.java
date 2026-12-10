package fr.rctarascon.platform.identity;

public final class InvalidAuthTokenException extends RuntimeException {

    public InvalidAuthTokenException() {
        super("The verification link is invalid or has expired.");
    }
}
