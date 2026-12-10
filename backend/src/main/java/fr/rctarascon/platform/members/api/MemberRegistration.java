package fr.rctarascon.platform.members.api;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public interface MemberRegistration {

    MemberRegistrationResult createPendingMember(PendingMemberRequest request);

    sealed interface MemberRegistrationResult permits CreatedMember, PotentialMemberMatch {}

    record CreatedMember(UUID memberId) implements MemberRegistrationResult {
        public CreatedMember {
            Objects.requireNonNull(memberId, "memberId is required");
        }
    }

    record PotentialMemberMatch() implements MemberRegistrationResult {}

    record PendingMemberRequest(
            String firstName,
            String lastName,
            LocalDate birthDate,
            String contactEmail) {

        public PendingMemberRequest {
            requireText(firstName, "firstName");
            requireText(lastName, "lastName");
            Objects.requireNonNull(birthDate, "birthDate is required");
            requireText(contactEmail, "contactEmail");
        }

        private static void requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " must not be blank");
            }
        }
    }
}
