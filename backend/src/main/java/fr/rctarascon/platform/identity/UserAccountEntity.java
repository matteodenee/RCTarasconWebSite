package fr.rctarascon.platform.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_account")
class UserAccountEntity {

    @Id
    private UUID id;

    @Column(name = "member_id", nullable = false, unique = true)
    private UUID memberId;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected UserAccountEntity() {}

    UserAccountEntity(UUID id, UUID memberId, String email, String passwordHash, Instant createdAt) {
        this.id = id;
        this.memberId = memberId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
        this.enabled = false;
    }

    UUID id() {
        return id;
    }

    UUID memberId() { return memberId; }
    String passwordHash() { return passwordHash; }
    boolean canSignIn() { return enabled && emailVerifiedAt != null; }
    void loggedIn(Instant now) { lastLoginAt = now; }
    void disable() { enabled = false; }
    boolean enabled() { return enabled; }

    String email() {
        return email;
    }

    void verifyEmail(Instant verifiedAt) {
        emailVerifiedAt = verifiedAt;
        enabled = true;
    }

    void activateFromInvitation(String encodedPassword, Instant activatedAt) {
        passwordHash = encodedPassword;
        verifyEmail(activatedAt);
    }
}
