package fr.rctarascon.platform.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_token")
class AuthTokenEntity {

    @Id
    private UUID id;

    @Column(name = "account_id")
    private UUID accountId;

    @Column(nullable = false, length = 30)
    private String purpose;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AuthTokenEntity() {}

    AuthTokenEntity(
            UUID id,
            UUID accountId,
            String purpose,
            String tokenHash,
            Instant expiresAt,
            Instant createdAt) {
        this.id = id;
        this.accountId = accountId;
        this.purpose = purpose;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    UUID accountId() {
        return accountId;
    }

    UUID id() {
        return id;
    }

    String purpose() {
        return purpose;
    }

    Instant expiresAt() {
        return expiresAt;
    }

    boolean isConsumed() {
        return consumedAt != null;
    }

    void consume(Instant consumedAt) {
        this.consumedAt = consumedAt;
    }
}
