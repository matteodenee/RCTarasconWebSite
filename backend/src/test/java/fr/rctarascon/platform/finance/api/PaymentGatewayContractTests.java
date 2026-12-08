package fr.rctarascon.platform.finance.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentGatewayContractTests {

    @Test
    void paymentRequestCarriesAmountAsIntegerCents() {
        var request = new PaymentGateway.PaymentRequest(
                UUID.randomUUID(),
                12_345L,
                "EUR",
                URI.create("https://example.test/payment/return"));

        assertThat(request.amountCents()).isEqualTo(12_345L);
    }

    @Test
    void paymentRequestRejectsNonPositiveAmounts() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PaymentGateway.PaymentRequest(
                UUID.randomUUID(),
                0L,
                "EUR",
                URI.create("https://example.test/payment/return")));
    }

    @Test
    void paymentSessionRequiresAnExpiryAfterCreation() {
        var createdAt = Instant.parse("2026-12-08T14:30:00Z");

        assertThatIllegalArgumentException().isThrownBy(() -> new PaymentGateway.PaymentSession(
                "provider-session",
                URI.create("https://example.test/payment/provider-session"),
                createdAt,
                createdAt));
    }
}
