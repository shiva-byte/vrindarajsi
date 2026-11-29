package in.vrindarajsi.store.modules.orders;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, UUID> {
    @EntityGraph(attributePaths = {"order", "customer", "items", "items.orderItem"})
    List<ReturnRequest> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<ReturnRequest> findAllByOrderByCreatedAtDesc();
    @Query("select count(request) from ReturnRequest request where request.status = :status")
    long countByStatus(@Param("status") String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from ReturnRequest request join fetch request.order where request.id = :id")
    java.util.Optional<ReturnRequest> findForRefundUpdate(@Param("id") UUID id);
}