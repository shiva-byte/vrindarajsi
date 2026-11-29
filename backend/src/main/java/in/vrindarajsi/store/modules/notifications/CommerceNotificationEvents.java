package in.vrindarajsi.store.modules.notifications;

public final class CommerceNotificationEvents {
    private CommerceNotificationEvents() { }

    public record OrderPaid(String recipient, String orderNumber, String amount, String currency) { }
    public record ShipmentUpdated(String recipient, String orderNumber, String status, String trackingNumber) { }
    public record RefundProcessed(String recipient, String orderNumber, String amount, String currency, String refundReference) { }
}
