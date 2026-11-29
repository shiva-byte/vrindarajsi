package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.authentication.UserRole;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class ShipmentServiceIntegrationTest {
    @Autowired private ShipmentService shipments;
    @Autowired private ShipmentRepository shipmentRepository;
    @Autowired private AppUserRepository users;
    @Autowired private OrderRepository orders;
    @Autowired private OrderItemRepository orderItems;
    @MockitoBean private ShiprocketApiClient shiprocket;

    private AppUser actor;
    private CommerceOrder order;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        actor = users.save(new AppUser("shipping-admin-" + suffix + "@example.test", "Shipping Admin", "hash", UserRole.ORDER_MANAGER));
        order = new CommerceOrder("VR" + suffix.substring(0, 20), null, "guest-" + suffix + "@example.test", "+919876543210",
                "shipping-key-" + suffix, "INR", 10000, 0, 0, 0, 10000,
                "{\"fullName\":\"Customer Name\",\"email\":\"guest@example.test\",\"phone\":\"+919876543210\",\"addressLine\":\"12 Test Street\",\"city\":\"Mumbai\",\"region\":\"Maharashtra\",\"postalCode\":\"400001\",\"countryCode\":\"IN\"}");
        order.markPaymentPaid();
        order.updateFulfillmentStatus(OrderStatus.PROCESSING);
        order = orders.save(order);
        orderItems.save(new OrderItemSnapshot(order, null, "Test product", "SKU-SHIP-1", "M", 10000, 0, 0, 1));
    }

    @Test
    void savesShipmentSeparatelyAndReturnsProviderAwb() {
        when(shiprocket.isConfigured()).thenReturn(true);
        when(shiprocket.createAndAssign(any())).thenReturn(new ShiprocketGateway.ShipmentResult("12345", "67890", "AWB-123", "Courier One", "AWB_ASSIGNED"));
        ShipmentDtos.CreateRequest request = new ShipmentDtos.CreateRequest(12, new BigDecimal("20"), new BigDecimal("15"), new BigDecimal("8"), new BigDecimal("0.5"));

        ShipmentDtos.ShipmentView created = shipments.create(order.getId(), actor.getEmail(), "127.0.0.1", request);

        assertEquals("AWB-123", created.trackingNumber());
        assertEquals("12345", created.providerReference());
        assertEquals("AWB_ASSIGNED", created.status());
        assertEquals(PaymentStatus.PAID, orders.findById(order.getId()).orElseThrow().getPaymentStatus());
        assertEquals(1, shipmentRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId()).size());
        verify(shiprocket).createAndAssign(any());
    }

    @Test
    void pickupAndLabelStatePersistWithoutChangingTrackingOrPaymentState() {
        when(shiprocket.isConfigured()).thenReturn(true);
        when(shiprocket.createAndAssign(any())).thenReturn(new ShiprocketGateway.ShipmentResult("12345", "67890", "AWB-123", "Courier One", "AWB_ASSIGNED"));
        ShipmentDtos.CreateRequest request = new ShipmentDtos.CreateRequest(12, new BigDecimal("20"), new BigDecimal("15"), new BigDecimal("8"), new BigDecimal("0.5"));
        ShipmentDtos.ShipmentView created = shipments.create(order.getId(), actor.getEmail(), "127.0.0.1", request);
        when(shiprocket.schedulePickup("67890")).thenReturn(new ShiprocketGateway.PickupResult("SCHEDULED", java.time.Instant.now().toString()));
        when(shiprocket.generateLabel("67890")).thenReturn("https://labels.example.test/AWB-123.pdf");

        ShipmentDtos.ShipmentView pickup = shipments.schedulePickup(order.getId(), created.id(), actor.getEmail(), "127.0.0.1");
        ShipmentDtos.ShipmentView label = shipments.generateLabel(order.getId(), created.id(), actor.getEmail(), "127.0.0.1");

        assertEquals("SCHEDULED", pickup.pickupStatus());
        assertEquals("https://labels.example.test/AWB-123.pdf", label.labelUrl());
        assertEquals("AWB_ASSIGNED", label.status());
        assertEquals(PaymentStatus.PAID, orders.findById(order.getId()).orElseThrow().getPaymentStatus());
        verify(shiprocket).schedulePickup("67890");
        verify(shiprocket).generateLabel("67890");
    }
}
