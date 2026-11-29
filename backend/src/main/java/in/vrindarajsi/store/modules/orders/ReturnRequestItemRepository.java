package in.vrindarajsi.store.modules.orders;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReturnRequestItemRepository extends JpaRepository<ReturnRequestItem, UUID> {
    boolean existsByOrderItemId(UUID orderItemId);
}