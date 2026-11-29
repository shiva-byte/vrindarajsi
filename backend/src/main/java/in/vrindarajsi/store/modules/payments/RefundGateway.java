package in.vrindarajsi.store.modules.payments;

public interface RefundGateway {
    boolean isConfigured();
    Refund createRefund(String paymentId, long amountMinor, String currency, String idempotencyKey, String orderNumber, String returnRequestId);

    record Refund(String providerRefundId, String paymentId, long amountMinor, String currency, String status) { }
}