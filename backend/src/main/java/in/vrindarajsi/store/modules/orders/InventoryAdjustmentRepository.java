package in.vrindarajsi.store.modules.orders;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryAdjustmentRepository extends JpaRepository<InventoryAdjustment, UUID> {
    @EntityGraph(attributePaths = {"variant", "actor"})
    List<InventoryAdjustment> findAllByVariantIdOrderByCreatedAtDesc(UUID variantId);
}