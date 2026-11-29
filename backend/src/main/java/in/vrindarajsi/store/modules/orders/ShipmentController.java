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
public class ShipmentController {
    private final ShipmentService shipments;
    public ShipmentController(ShipmentService shipments) { this.shipments = shipments; }

    @PostMapping("/api/v1/admin/orders/{orderId}/shipments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ShipmentDtos.ShipmentView create(@PathVariable UUID orderId, @AuthenticationPrincipal String actorEmail,
            HttpServletRequest request, @Valid @RequestBody ShipmentDtos.CreateRequest body) {
        return shipments.create(orderId, actorEmail, request.getRemoteAddr(), body);
    }

    @GetMapping("/api/v1/admin/orders/{orderId}/shipments")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public List<ShipmentDtos.ShipmentView> list(@PathVariable UUID orderId) { return shipments.list(orderId); }

    @PostMapping("/api/v1/admin/orders/{orderId}/shipments/{shipmentId}/pickup")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ShipmentDtos.ShipmentView schedulePickup(@PathVariable UUID orderId, @PathVariable UUID shipmentId,
            @AuthenticationPrincipal String actorEmail, HttpServletRequest request) {
        return shipments.schedulePickup(orderId, shipmentId, actorEmail, request.getRemoteAddr());
    }

    @PostMapping("/api/v1/admin/orders/{orderId}/shipments/{shipmentId}/label")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ShipmentDtos.ShipmentView label(@PathVariable UUID orderId, @PathVariable UUID shipmentId,
            @AuthenticationPrincipal String actorEmail, HttpServletRequest request) {
        return shipments.generateLabel(orderId, shipmentId, actorEmail, request.getRemoteAddr());
    }
}