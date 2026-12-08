package fr.rctarascon.platform.finance.api;

import java.net.URI;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public interface PaymentGateway {

    PaymentSession startPayment(PaymentRequest request);

    record PaymentRequest(UUID paymentId, long amountCents, String currency, URI returnUri) {

        private static final Pattern ISO_CURRENCY = Pattern.compile("[A-Z]{3}");

        public PaymentRequest {
            Objects.requireNonNull(paymentId, "paymentId is required");
            Objects.requireNonNull(currency, "currency is required");
            Objects.requireNonNull(returnUri, "returnUri is required");
            if (amountCents <= 0) {
                throw new IllegalArgumentException("amountCents must be positive");
            }
            if (!ISO_CURRENCY.matcher(currency).matches()) {
                throw new IllegalArgumentException("currency must be a three-letter uppercase ISO code");
            }
            if (!returnUri.isAbsolute()) {
                throw new IllegalArgumentException("returnUri must be absolute");
            }
        }
    }

    record PaymentSession(String providerSessionId, URI redirectUri, Instant createdAt, Instant expiresAt) {

        public PaymentSession {
            Objects.requireNonNull(providerSessionId, "providerSessionId is required");
            Objects.requireNonNull(redirectUri, "redirectUri is required");
            Objects.requireNonNull(createdAt, "createdAt is required");
            Objects.requireNonNull(expiresAt, "expiresAt is required");
            if (providerSessionId.isBlank()) {
                throw new IllegalArgumentException("providerSessionId must not be blank");
            }
            if (!redirectUri.isAbsolute()) {
                throw new IllegalArgumentException("redirectUri must be absolute");
            }
            if (!expiresAt.isAfter(createdAt)) {
                throw new IllegalArgumentException("expiresAt must be after createdAt");
            }
        }
    }
}
