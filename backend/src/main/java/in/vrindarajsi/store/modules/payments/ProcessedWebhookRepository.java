package in.vrindarajsi.store.modules.payments;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedWebhookRepository extends JpaRepository<ProcessedWebhook, UUID> {
    boolean existsByProviderAndEventId(String provider, String eventId);
}