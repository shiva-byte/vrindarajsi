package in.vrindarajsi.store.modules.orders;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomerShipmentController {
    private final CustomerShipmentService shipments;
    public CustomerShipmentController(CustomerShipmentService shipments) { this.shipments = shipments; }

    @GetMapping("/api/v1/customer/orders/{orderId}/shipments")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<ShipmentDtos.ShipmentView> list(@AuthenticationPrincipal String email, @PathVariable UUID orderId) {
        return shipments.list(email, orderId);
    }
}