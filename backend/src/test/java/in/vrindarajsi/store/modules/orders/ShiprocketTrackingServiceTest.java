package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.payments.ProcessedWebhook;
import in.vrindarajsi.store.modules.payments.ProcessedWebhookRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShiprocketTrackingServiceTest {
    @Mock private ShipmentRepository shipments;
    @Mock private ProcessedWebhookRepository processed;
    private ShiprocketTrackingService service;

    @BeforeEach
    void setUp() {
        service = new ShiprocketTrackingService(shipments, processed, new ObjectMapper(), "configured-webhook-token");
    }

    @Test
    void rejectsWebhookWithoutConfiguredToken() {
        assertThrows(ApiException.class, () -> service.process("wrong-token", "{}"));
        verify(processed, never()).saveAndFlush(any(ProcessedWebhook.class));
    }

    @Test
    void updatesShipmentOnlyAndDeduplicatesPayload() throws Exception {
        CommerceOrder order = new CommerceOrder("VR260101ABCDEFGH1234", null, "guest@example.test", "+919876543210", "ship-test-key", "INR", 10000, 0, 0, 0, 10000, "{}");
        order.markPaymentPaid();
        Shipment shipment = new Shipment(order, "SHIPROCKET", "12345");
        String payload = """
                {"sr_order_id":12345,"awb":"AWB-123","shipment_status":"IN TRANSIT","scans":[{"activity":"Picked up"}]}
                """;
        when(processed.existsByProviderAndEventId(org.mockito.ArgumentMatchers.eq("SHIPROCKET"), any())).thenReturn(false);
        when(shipments.findByProviderAndProviderReference("SHIPROCKET", "12345")).thenReturn(java.util.Optional.of(shipment));

        service.process("configured-webhook-token", payload);

        assertEquals("IN_TRANSIT", shipment.getStatus());
        assertEquals("AWB-123", shipment.getTrackingNumber());
        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(1, new ObjectMapper().readTree(shipment.getTrackingEvents()).size());
        verify(processed).saveAndFlush(any(ProcessedWebhook.class));
    }
}