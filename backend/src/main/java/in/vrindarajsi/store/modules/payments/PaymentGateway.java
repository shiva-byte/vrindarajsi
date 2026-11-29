package in.vrindarajsi.store.modules.payments;

public interface PaymentGateway {
    boolean isConfigured();
    PaymentOrder createOrder(String receipt, long amountMinor, String currency, String idempotencyKey);
    boolean verifyWebhook(String payload, String signature);
    String publicKeyId();

    record PaymentOrder(String providerOrderId, long amountMinor, String currency) { }
}