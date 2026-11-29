package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditQueryService {
    private final AuditEventRepository events;
    private final ObjectMapper objectMapper;

    public AuditQueryService(AuditEventRepository events, ObjectMapper objectMapper) {
        this.events = events;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public AuditEventDtos.AuditEventPage search(String actorEmail, String action, String resourceType, Instant from, Instant to, int page, int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be non-negative and pageSize must be between 1 and 100.");
        if (from != null && to != null && from.isAfter(to)) throw new ApiException(HttpStatus.BAD_REQUEST, "The audit period start must not be after its end.");

        String actorFilter = normalized(actorEmail);
        String actionFilter = normalized(action);
        String resourceFilter = normalized(resourceType);
        Specification<AuditEvent> specification = (root, query, builder) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (actorFilter != null) predicates.add(builder.equal(builder.lower(root.join("actor").get("email")), actorFilter));
            if (actionFilter != null) predicates.add(builder.equal(builder.lower(root.get("action")), actionFilter));
            if (resourceFilter != null) predicates.add(builder.equal(builder.lower(root.get("resourceType")), resourceFilter));
            if (from != null) predicates.add(builder.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(builder.lessThan(root.get("createdAt"), to));
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };

        Page<AuditEventDtos.AuditEventView> result = events.findAll(specification,
                        PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::view);
        return new AuditEventDtos.AuditEventPage(result, "Audit records are immutable. Retention cleanup is disabled by default; configure only under the approved privacy policy.");
    }

    private AuditEventDtos.AuditEventView view(AuditEvent event) {
        return new AuditEventDtos.AuditEventView(event.getId(), event.getActor() == null ? null : event.getActor().getEmail(), event.getCreatedAt(),
                event.getIpAddress(), event.getAction(), event.getResourceType(), event.getResourceId(), parse(event.getOldValue()), parse(event.getNewValue()));
    }

    private JsonNode parse(String value) {
        if (value == null) return null;
        try { return objectMapper.readTree(value); }
        catch (com.fasterxml.jackson.core.JsonProcessingException exception) { throw new IllegalStateException("Stored audit value is invalid JSON.", exception); }
    }

    private String normalized(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}