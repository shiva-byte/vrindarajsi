package in.vrindarajsi.store.modules.payments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import in.vrindarajsi.store.modules.orders.CommerceOrder;
import in.vrindarajsi.store.modules.orders.OrderItemRepository;
import in.vrindarajsi.store.modules.orders.OrderItemSnapshot;
import in.vrindarajsi.store.modules.orders.OrderStatus;
import in.vrindarajsi.store.modules.orders.PaymentRecord;
import in.vrindarajsi.store.modules.orders.PaymentRecordRepository;
import in.vrindarajsi.store.modules.orders.PaymentStatus;
import in.vrindarajsi.store.modules.orders.RefundService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentWebhookServiceTest {
    @Mock private PaymentGateway gateway;
    @Mock private ProcessedWebhookRepository processed;
    @Mock private PaymentRecordRepository payments;
    @Mock private OrderItemRepository orderItems;
    @Mock private RefundService refunds;

    private PaymentWebhookService service;

    @BeforeEach
    void setUp() {
        service = new PaymentWebhookService(gateway, processed, payments, orderItems, new ObjectMapper(), refunds);
    }

    @Test
    void forgedSignatureDoesNotReadOrChangePaymentState() {
        when(gateway.verifyWebhook("{}", "bad-signature")).thenReturn(false);

        assertThrows(ApiException.class, () -> service.process("event-1", "bad-signature", "{}"));

        verify(payments, never()).findByProviderAndProviderReference(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        verify(processed, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void capturedPaymentUpdatesPaymentAndResolvesInventoryOnce() {
        String payload = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"order_id":"pay_order_1","id":"pay_1","amount":2500,"currency":"INR"}}}}
                """;
        CommerceOrder order = new CommerceOrder("VR260101ABCDEFGH1234", null, "guest@example.test", "+919876543210", "idempotency-key-1", "INR", 2500, 0, 0, 0, 2500, "{}");
        PaymentRecord payment = new PaymentRecord(order, "RAZORPAY", "pay_order_1", 2500, "INR");
        ProductVariant variant = new ProductVariant("SKU-1", "M", "Indigo", "Cotton", 3000, 2500, "INR", 5, 1);
        variant.reserve(1);
        OrderItemSnapshot item = new OrderItemSnapshot(order, variant, "Sample kurta", "SKU-1", "M / Indigo", 2500, 0, 0, 1);

        when(gateway.verifyWebhook(payload, "valid")).thenReturn(true);
        when(processed.existsByProviderAndEventId("RAZORPAY", "event-1")).thenReturn(false);
        when(payments.findByProviderAndProviderReference("RAZORPAY", "pay_order_1")).thenReturn(Optional.of(payment));
        when(orderItems.findAllByOrderId(order.getId())).thenReturn(List.of(item));

        service.process("event-1", "valid", payload);

        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertEquals(4, variant.getStockQuantity());
        assertEquals(0, variant.getReservedQuantity());
        assertEquals(1, variant.getSoldQuantity());
        verify(processed).saveAndFlush(org.mockito.ArgumentMatchers.any(ProcessedWebhook.class));
    }

    @Test
    void verifiedRefundWebhookReachesRefundReconciliationOnce() {
        String payload = """
                {"event":"refund.processed","payload":{"refund":{"entity":{"id":"rfnd_1","payment_id":"pay_1","amount":2500,"currency":"INR","status":"processed"}},"payment":{"entity":{"id":"pay_1"}}}}
                """;
        when(gateway.verifyWebhook(payload, "valid")).thenReturn(true);
        when(processed.existsByProviderAndEventId("RAZORPAY", "event-refund-1")).thenReturn(false);

        service.process("event-refund-1", "valid", payload);

        verify(refunds).processWebhook(org.mockito.ArgumentMatchers.any(JsonNode.class));
        verify(processed).saveAndFlush(org.mockito.ArgumentMatchers.any(ProcessedWebhook.class));
    }

    @Test
    void duplicateRefundWebhookIsIgnored() {
        when(gateway.verifyWebhook("{}", "valid")).thenReturn(true);
        when(processed.existsByProviderAndEventId("RAZORPAY", "event-refund-1")).thenReturn(true);

        service.process("event-refund-1", "valid", "{}");

        verify(refunds, never()).processWebhook(org.mockito.ArgumentMatchers.any(JsonNode.class));
    }
}