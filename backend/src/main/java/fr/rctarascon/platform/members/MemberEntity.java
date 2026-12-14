package fr.rctarascon.platform.members;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "member")
class MemberEntity {

    @Id
    private UUID id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "normalized_first_name", nullable = false, length = 100)
    private String normalizedFirstName;

    @Column(name = "normalized_last_name", nullable = false, length = 100)
    private String normalizedLastName;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(length = 255)
    private String email;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "validation_status", nullable = false, length = 20)
    private String validationStatus;

    @Column(nullable = false, length = 20)
    private String origin;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MemberEntity() {}

    MemberEntity(
            UUID id,
            String firstName,
            String lastName,
            String normalizedFirstName,
            String normalizedLastName,
            LocalDate birthDate,
            String email,
            Instant now) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.normalizedFirstName = normalizedFirstName;
        this.normalizedLastName = normalizedLastName;
        this.birthDate = birthDate;
        this.email = email;
        this.status = "ACTIVE";
        this.validationStatus = "PENDING";
        this.origin = "SELF_SIGNUP";
        this.createdAt = now;
        this.updatedAt = now;
    }

    UUID id() {
        return id;
    }

    fr.rctarascon.platform.members.api.MemberAccess.State accessState() {
        return new fr.rctarascon.platform.members.api.MemberAccess.State(status, validationStatus);
    }
}
