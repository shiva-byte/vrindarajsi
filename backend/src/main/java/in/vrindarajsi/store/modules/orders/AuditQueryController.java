package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.orders.AuditEventDtos.AuditEventPage;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuditQueryController {
    private final AuditQueryService audit;
    public AuditQueryController(AuditQueryService audit) { this.audit = audit; }

    @GetMapping("/api/v1/admin/audit-events")
    @PreAuthorize("hasRole('STORE_ADMIN')")
    public AuditEventPage search(@RequestParam(required = false) String actorEmail,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        return audit.search(actorEmail, action, resourceType, from, to, page, pageSize);
    }
}