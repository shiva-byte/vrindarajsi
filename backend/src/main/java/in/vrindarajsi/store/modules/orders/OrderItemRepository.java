package in.vrindarajsi.store.modules.orders;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItemSnapshot, UUID> {
    @EntityGraph(attributePaths = "variant")
    List<OrderItemSnapshot> findAllByOrderId(UUID orderId);
}