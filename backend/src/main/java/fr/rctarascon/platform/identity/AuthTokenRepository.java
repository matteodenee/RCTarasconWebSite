package fr.rctarascon.platform.identity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface AuthTokenRepository extends JpaRepository<AuthTokenEntity, UUID> {}
