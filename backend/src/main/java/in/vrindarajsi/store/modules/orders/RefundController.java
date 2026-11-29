package in.vrindarajsi.store.modules.orders;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RefundController {
    private final RefundService refunds;
    public RefundController(RefundService refunds) { this.refunds = refunds; }

    @PostMapping("/api/v1/admin/returns/{returnId}/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public RefundDtos.RefundView request(@PathVariable UUID returnId, @AuthenticationPrincipal String actorEmail,
            HttpServletRequest request, @Valid @RequestBody RefundDtos.CreateRequest body) {
        return refunds.request(returnId, actorEmail, request.getRemoteAddr(), body);
    }

    @GetMapping("/api/v1/admin/returns/{returnId}/refunds")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public List<RefundDtos.RefundView> list(@PathVariable UUID returnId) { return refunds.listForReturn(returnId); }
}