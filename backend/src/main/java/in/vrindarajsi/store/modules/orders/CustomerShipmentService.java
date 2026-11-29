package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerShipmentService {
    private final AppUserRepository users;
    private final OrderRepository orders;
    private final ShipmentRepository shipments;

    public CustomerShipmentService(AppUserRepository users, OrderRepository orders, ShipmentRepository shipments) {
        this.users = users;
        this.orders = orders;
        this.shipments = shipments;
    }

    @Transactional(readOnly = true)
    public List<ShipmentDtos.ShipmentView> list(String email, UUID orderId) {
        AppUser customer = users.findByEmailIgnoreCase(email).filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        CommerceOrder order = orders.findById(orderId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order was not found."));
        if (order.getCustomer() == null || !order.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Order was not found.");
        }
        return shipments.findAllByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(shipment -> new ShipmentDtos.ShipmentView(shipment.getId(), orderId, order.getOrderNumber(), shipment.getProvider(),
                    shipment.getProviderReference(), shipment.getProviderShipmentId(), shipment.getTrackingNumber(), shipment.getStatus(),
                    shipment.getPickupStatus(), shipment.getPickupScheduledAt(), shipment.getLabelUrl(), shipment.getCreatedAt())).toList();
    }
}