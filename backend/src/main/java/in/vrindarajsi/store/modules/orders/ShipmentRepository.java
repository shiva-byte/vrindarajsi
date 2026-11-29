package in.vrindarajsi.store.modules.orders;

import java.util.Optional;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID> {
    Optional<Shipment> findByProviderAndProviderReference(String provider, String providerReference);
    Optional<Shipment> findFirstByOrderIdAndProvider(UUID orderId, String provider);
    List<Shipment> findAllByOrderIdOrderByCreatedAtDesc(UUID orderId);
    Optional<Shipment> findFirstByProviderAndTrackingNumber(String provider, String trackingNumber);
}