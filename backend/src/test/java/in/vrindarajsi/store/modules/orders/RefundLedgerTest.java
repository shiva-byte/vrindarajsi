package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RefundLedgerTest {
    @Test
    void eligibleValueProratesDiscountAndTaxForReturnedQuantity() {
        CommerceOrder order = new CommerceOrder("VR260101ABCDEFGH1234", null, "guest@example.test", "+919876543210", "refund-test-key", "INR", 330, 0, 0, 0, 330, "{}");
        OrderItemSnapshot item = new OrderItemSnapshot(order, null, "Sample kurta", "SKU-1", "M", 150, 60, 30, 2);
        ReturnRequestItem returnedOne = new ReturnRequestItem(item, 1);
        ReturnRequestItem returnedBoth = new ReturnRequestItem(item, 2);

        assertEquals(135, ReturnRefundCalculator.eligibleAmount(returnedOne));
        assertEquals(270, ReturnRefundCalculator.eligibleAmount(returnedBoth));
    }

    @Test
    void paymentTotalsAccumulatePartialRefundsAndRejectOverRefunds() {
        CommerceOrder order = new CommerceOrder("VR260101ABCDEFGH1235", null, "guest@example.test", "+919876543210", "refund-test-key-2", "INR", 10000, 0, 0, 0, 10000, "{}");
        PaymentRecord payment = new PaymentRecord(order, "RAZORPAY", "pay_test_1", 10000, "INR");

        payment.applyRefund(4000);
        assertEquals(4000, payment.getAmountRefundedMinor());
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, payment.getStatus());
        payment.applyRefund(6000);
        assertEquals(10000, payment.getAmountRefundedMinor());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertThrows(IllegalArgumentException.class, () -> payment.applyRefund(1));
    }
}