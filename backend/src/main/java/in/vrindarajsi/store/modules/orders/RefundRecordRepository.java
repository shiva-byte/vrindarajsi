package in.vrindarajsi.store.modules.orders;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefundRecordRepository extends JpaRepository<RefundRecord, UUID> {
    List<RefundRecord> findAllByPaymentId(UUID paymentId);
    List<RefundRecord> findAllByReturnRequestId(UUID returnRequestId);
    Optional<RefundRecord> findByProviderAndProviderReference(String provider, String providerReference);
    Optional<RefundRecord> findByProviderAndIdempotencyKey(String provider, String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select refund from RefundRecord refund where refund.id = :id")
    Optional<RefundRecord> findForUpdate(@Param("id") UUID id);
}