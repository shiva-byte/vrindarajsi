package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditEventService {
    private final AuditEventRepository events;
    private final AppUserRepository users;
    private final ObjectMapper objectMapper;

    public AuditEventService(AuditEventRepository events, AppUserRepository users, ObjectMapper objectMapper) {
        this.events = events;
        this.users = users;
        this.objectMapper = objectMapper;
    }

    public void record(String actorEmail, String action, String resourceType, String resourceId, String ipAddress, Object oldValue, Object newValue) {
        AppUser actor = actorEmail == null ? null : users.findByEmailIgnoreCase(actorEmail).orElse(null);
        events.save(new AuditEvent(actor, action, resourceType, resourceId, ipAddress, serialize(oldValue), serialize(newValue)));
    }

    private String serialize(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Audit record could not be serialized.", exception);
        }
    }
}