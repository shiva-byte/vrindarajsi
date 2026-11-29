package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.authentication.UserRole;
import in.vrindarajsi.store.modules.payments.RefundGateway;
import in.vrindarajsi.store.modules.payments.RazorpayPaymentGateway;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class RefundServiceIntegrationTest {
    @Autowired private RefundService refunds;
    @Autowired private AppUserRepository users;
    @Autowired private OrderRepository orders;
    @Autowired private PaymentRecordRepository payments;
    @Autowired private OrderItemRepository orderItems;
    @Autowired private ReturnRequestRepository returnRequests;
    @Autowired private RefundRecordRepository refundRecords;
    @MockitoBean private RazorpayPaymentGateway gateway;

    private AppUser actor;
    private CommerceOrder order;
    private PaymentRecord payment;
    private ReturnRequest returnRequest;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        actor = users.save(new AppUser("refund-admin-" + suffix + "@example.test", "Refund Admin", "hash", UserRole.STORE_ADMIN));
        String orderNumber = "VR" + suffix.substring(0, 20);
        order = orders.save(new CommerceOrder(orderNumber, null, "guest-" + suffix + "@example.test", "+919876543210", "refund-key-" + suffix, "INR", 3000, 500, 100, 0, 2600, "{}"));
        order.markPaymentPaid();
        order = orders.save(order);
        payment = payments.save(new PaymentRecord(order, "RAZORPAY", "pay_" + suffix, 2600, "INR"));
        payment.updateProviderStatus(PaymentStatus.PAID, "pay_" + suffix);
        payment = payments.save(payment);
    order.updatePaymentStatus(PaymentStatus.PAID);
        OrderItemSnapshot item = orderItems.save(new OrderItemSnapshot(order, null, "Test product", "SKU-REFUND-1", "M", 3000, 500, 100, 1));
        returnRequest = returnRequests.save(new ReturnRequest(order, null, "Size or fit"));
        returnRequest.addItem(new ReturnRequestItem(item, 1));
        returnRequest.updateStatus("RECEIVED", "Return inspected");
        returnRequests.save(returnRequest);
    }

    @Test
    void processedProviderRefundUpdatesSeparatePaymentAndReturnState() {
        when(gateway.createRefund(payment.getProviderReference(), 2600, "INR", "refund-test-key-123", order.getOrderNumber(), returnRequest.getId().toString()))
            .thenReturn(new RefundGateway.Refund("rfnd_test_1", payment.getProviderReference(), 2600, "INR", "processed"));
        RefundDtos.CreateRequest request = new RefundDtos.CreateRequest(2600L, true, "refund-test-key-123", "Inspected return");

        RefundDtos.RefundView result = refunds.request(returnRequest.getId(), actor.getEmail(), "127.0.0.1", request);

        assertEquals(RefundStatus.PROCESSED, result.status());
        assertEquals(PaymentStatus.REFUNDED, payments.findById(payment.getId()).orElseThrow().getStatus());
        assertEquals(PaymentStatus.REFUNDED, orders.findById(order.getId()).orElseThrow().getPaymentStatus());
        assertEquals("REFUNDED", returnRequests.findById(returnRequest.getId()).orElseThrow().getStatus());
        verify(gateway).createRefund(payment.getProviderReference(), 2600, "INR", "refund-test-key-123", order.getOrderNumber(), returnRequest.getId().toString());
    }
}
