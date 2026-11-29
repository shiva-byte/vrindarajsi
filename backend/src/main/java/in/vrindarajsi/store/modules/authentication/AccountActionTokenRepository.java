package in.vrindarajsi.store.modules.authentication;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountActionTokenRepository extends JpaRepository<AccountActionToken, UUID> {
    void deleteAllByUserIdAndPurposeAndUsedAtIsNull(UUID userId, AccountTokenPurpose purpose);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from AccountActionToken token join fetch token.user where token.tokenHash = :tokenHash and token.purpose = :purpose")
    Optional<AccountActionToken> findForUpdate(@Param("tokenHash") String tokenHash, @Param("purpose") AccountTokenPurpose purpose);
}