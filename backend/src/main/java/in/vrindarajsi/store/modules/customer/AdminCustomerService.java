package in.vrindarajsi.store.modules.customer;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.authentication.UserRole;
import in.vrindarajsi.store.modules.authentication.RefreshTokenRepository;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import in.vrindarajsi.store.modules.orders.OrderRepository;
import in.vrindarajsi.store.common.ApiException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminCustomerService {
    private final AppUserRepository users;
    private final OrderRepository orders;
    private final AuditEventService audit;
    private final RefreshTokenRepository refreshTokens;
    public AdminCustomerService(AppUserRepository users, OrderRepository orders, AuditEventService audit, RefreshTokenRepository refreshTokens) { this.users = users; this.orders = orders; this.audit = audit; this.refreshTokens = refreshTokens; }

    @Transactional(readOnly = true)
    public Page<CustomerRecord> list(int page, int pageSize, String search) {
        if (page < 0 || pageSize < 1 || pageSize > 100) throw new in.vrindarajsi.store.common.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid page size.");
        String query = search == null || search.isBlank() ? null : search.trim().toLowerCase(Locale.ROOT);
        return users.searchByRole(UserRole.CUSTOMER, query, PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"))).map(this::record);
    }

    @Transactional(readOnly = true)
    public String exportCsv() {
        StringBuilder csv = new StringBuilder("Name,Email,Joined,Active\r\n");
        for (AppUser user : users.findAllByRoleOrderByCreatedAtDesc(UserRole.CUSTOMER)) {
            csv.append(cell(user.getDisplayName())).append(',').append(cell(user.getEmail())).append(',')
                    .append(cell(user.getCreatedAt().toString())).append(',').append(user.isActive()).append("\r\n");
        }
        return csv.toString();
    }

    @Transactional
    public CustomerRecord setActive(UUID customerId, String actorEmail, String ipAddress, boolean active) {
        AppUser customer = users.findById(customerId).filter(user -> user.getRole() == UserRole.CUSTOMER)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer was not found."));
        boolean previous = customer.isActive();
        if (active) customer.activate(); else customer.deactivate();
        if (previous && !active) refreshTokens.revokeAllForUser(customer.getId(), java.time.Instant.now());
        audit.record(actorEmail, active ? "CUSTOMER_UNBLOCKED" : "CUSTOMER_BLOCKED", "AppUser", customerId.toString(), ipAddress,
                new CustomerStatus(customer.getEmail(), previous), new CustomerStatus(customer.getEmail(), active));
        return record(customer);
    }

    private CustomerRecord record(AppUser user) { return new CustomerRecord(user.getId(), user.getDisplayName(), user.getEmail(), user.isActive(), user.getCreatedAt(), orders.countByCustomerId(user.getId())); }
    private String cell(String value) {
        String safe = value.matches("^[\\s]*[=+@-].*") ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
    public record CustomerStatus(String email, boolean active) { }
    public record CustomerRecord(UUID id, String displayName, String email, boolean active, java.time.Instant createdAt, long orderCount) { }
}