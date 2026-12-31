package fr.rctarascon.platform.identity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface UserAccountRepository extends JpaRepository<UserAccountEntity, UUID> {

    java.util.Optional<UserAccountEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    java.util.Optional<UserAccountEntity> findByMemberId(UUID memberId);
}
