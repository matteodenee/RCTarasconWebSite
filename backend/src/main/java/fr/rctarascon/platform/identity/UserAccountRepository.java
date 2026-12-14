package fr.rctarascon.platform.identity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface UserAccountRepository extends JpaRepository<UserAccountEntity, UUID> {

    boolean existsByEmailIgnoreCase(String email);
}
