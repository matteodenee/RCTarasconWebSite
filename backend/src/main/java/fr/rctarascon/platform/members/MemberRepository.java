package fr.rctarascon.platform.members;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MemberRepository extends JpaRepository<MemberEntity, UUID> {

    @Query("""
            SELECT (count(member) > 0)
            FROM MemberEntity member
            WHERE lower(member.email) = :email
               OR (member.normalizedFirstName = :firstName
                   AND member.normalizedLastName = :lastName
                   AND member.birthDate = :birthDate)
            """)
    boolean hasPotentialMatch(
            @Param("email") String normalizedEmail,
            @Param("firstName") String normalizedFirstName,
            @Param("lastName") String normalizedLastName,
            @Param("birthDate") LocalDate birthDate);
}
