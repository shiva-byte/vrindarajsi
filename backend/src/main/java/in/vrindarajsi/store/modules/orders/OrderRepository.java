package in.vrindarajsi.store.modules.orders;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CommerceOrder, UUID>, JpaSpecificationExecutor<CommerceOrder> {
    Optional<CommerceOrder> findByIdempotencyKey(String idempotencyKey);
    Optional<CommerceOrder> findByOrderNumber(String orderNumber);
    Page<CommerceOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    Page<CommerceOrder> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId, Pageable pageable);
    long countByCustomerId(UUID customerId);
    long countByCreatedAtAfter(Instant after);
    long countByOrderStatus(OrderStatus status);
    long countByPaymentStatusAndCreatedAtAfter(PaymentStatus status, Instant after);

    @Query("select coalesce(sum(order.totalMinor), 0) from CommerceOrder order where order.paymentStatus = :status and order.createdAt >= :after")
    long sumPaidRevenueSince(@Param("status") PaymentStatus status, @Param("after") Instant after);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select order from CommerceOrder order where order.id = :id")
    Optional<CommerceOrder> findByIdForUpdate(@Param("id") UUID id);
}