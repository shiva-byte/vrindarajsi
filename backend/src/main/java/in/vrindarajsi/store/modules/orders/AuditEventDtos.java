package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;

public final class AuditEventDtos {
    private AuditEventDtos() { }
    public record AuditEventView(UUID id, String actorEmail, Instant createdAt, String ipAddress, String action,
            String resourceType, String resourceId, JsonNode oldValue, JsonNode newValue) { }
    public record AuditEventPage(Page<AuditEventView> events, String note) { }
}