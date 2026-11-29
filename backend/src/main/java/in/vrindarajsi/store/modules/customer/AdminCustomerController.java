package in.vrindarajsi.store.modules.customer;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminCustomerController {
    private final AdminCustomerService customers;
    public AdminCustomerController(AdminCustomerService customers) { this.customers = customers; }
    @GetMapping("/api/v1/admin/customers")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public Page<AdminCustomerService.CustomerRecord> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int pageSize, @RequestParam(required = false) String query) { return customers.list(page, pageSize, query); }

    @GetMapping(value = "/api/v1/admin/customers/export", produces = "text/csv")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<String> export() {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=vrindarajsi-customers.csv")
                .body(customers.exportCsv());
    }

    @PatchMapping("/api/v1/admin/customers/{customerId}/active")
    @PreAuthorize("hasRole('STORE_ADMIN')")
    public AdminCustomerService.CustomerRecord active(@PathVariable java.util.UUID customerId,
            @AuthenticationPrincipal String actorEmail,
            HttpServletRequest request, @RequestBody Map<String, Boolean> body) {
        if (!body.containsKey("active")) throw new in.vrindarajsi.store.common.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Active status is required.");
        return customers.setActive(customerId, actorEmail, request.getRemoteAddr(), Boolean.TRUE.equals(body.get("active")));
    }
}