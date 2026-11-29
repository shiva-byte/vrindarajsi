package in.vrindarajsi.store.modules.orders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, UUID> {
    List<PaymentRecord> findAllByOrderIdOrderByCreatedAtDesc(UUID orderId);
    Optional<PaymentRecord> findByProviderReference(String providerReference);
    Optional<PaymentRecord> findFirstByOrderIdOrderByCreatedAtDesc(UUID orderId);
    Optional<PaymentRecord> findByProviderAndProviderReference(String provider, String providerReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from PaymentRecord payment where payment.order.id = :orderId order by payment.createdAt desc")
    Optional<PaymentRecord> findLatestForOrderForUpdate(@Param("orderId") UUID orderId);
}