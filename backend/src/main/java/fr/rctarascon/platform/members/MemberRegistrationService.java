package fr.rctarascon.platform.members;

import fr.rctarascon.platform.members.api.MemberRegistration;
import jakarta.persistence.EntityManager;
import java.text.Normalizer;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class MemberRegistrationService implements MemberRegistration {

    private final MemberRepository members;
    private final EntityManager entityManager;
    private final Clock clock;

    MemberRegistrationService(MemberRepository members, EntityManager entityManager, Clock clock) {
        this.members = members;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public MemberRegistrationResult createPendingMember(PendingMemberRequest request) {
        var firstName = cleanDisplayName(request.firstName());
        var lastName = cleanDisplayName(request.lastName());
        var normalizedFirstName = normalizeName(firstName);
        var normalizedLastName = normalizeName(lastName);
        var normalizedEmail = normalizeEmail(request.contactEmail());

        lockPotentialIdentity(normalizedFirstName, normalizedLastName, request.birthDate().toString());
        if (members.hasPotentialMatch(
                normalizedEmail,
                normalizedFirstName,
                normalizedLastName,
                request.birthDate())) {
            return new PotentialMemberMatch();
        }

        var member = new MemberEntity(
                UUID.randomUUID(),
                firstName,
                lastName,
                normalizedFirstName,
                normalizedLastName,
                request.birthDate(),
                normalizedEmail,
                clock.instant());
        return new CreatedMember(members.save(member).id());
    }

    private void lockPotentialIdentity(String firstName, String lastName, String birthDate) {
        entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(hashtextextended(?1, 0))")
                .setParameter(1, firstName + "|" + lastName + "|" + birthDate)
                .getSingleResult();
    }

    private static String cleanDisplayName(String value) {
        return value.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeName(String value) {
        return Normalizer.normalize(cleanDisplayName(value), Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
    }

    private static String normalizeEmail(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
