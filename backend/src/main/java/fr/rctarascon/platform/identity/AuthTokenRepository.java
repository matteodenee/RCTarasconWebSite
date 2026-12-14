package fr.rctarascon.platform.identity;

import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

interface AuthTokenRepository extends JpaRepository<AuthTokenEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT token FROM AuthTokenEntity token WHERE token.tokenHash = :tokenHash AND token.purpose = :purpose")
    java.util.Optional<AuthTokenEntity> findForUpdateByTokenHashAndPurpose(
            @Param("tokenHash") String tokenHash,
            @Param("purpose") String purpose);
}
