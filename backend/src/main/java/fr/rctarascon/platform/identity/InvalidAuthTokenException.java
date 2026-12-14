package fr.rctarascon.platform.identity;

public final class InvalidAuthTokenException extends fr.rctarascon.platform.shared.web.InvalidRequestException {

    public InvalidAuthTokenException() {
        super("The verification link is invalid or has expired.");
    }
}
