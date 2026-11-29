package in.vrindarajsi.store.modules.notifications;

import in.vrindarajsi.store.modules.authentication.TransactionalEmailSender;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.OrderPaid;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.RefundProcessed;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.ShipmentUpdated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CommerceNotificationListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(CommerceNotificationListener.class);
    private final TransactionalEmailSender emailSender;

    public CommerceNotificationListener(TransactionalEmailSender emailSender) {
        this.emailSender = emailSender;
    }

    @TransactionalEventListener
    public void orderPaid(OrderPaid event) {
        send(event.recipient(), "Order confirmed: " + event.orderNumber(),
                "Payment for order " + event.orderNumber() + " has been confirmed. Total: " + event.amount() + " " + event.currency() + ".");
    }

    @TransactionalEventListener
    public void shipmentUpdated(ShipmentUpdated event) {
        String tracking = event.trackingNumber() == null || event.trackingNumber().isBlank() ? "" : " Tracking number: " + event.trackingNumber() + ".";
        send(event.recipient(), "Shipment update: " + event.orderNumber(),
                "Shipment for order " + event.orderNumber() + " is now " + event.status().replace('_', ' ') + "." + tracking);
    }

    @TransactionalEventListener
    public void refundProcessed(RefundProcessed event) {
        String reference = event.refundReference() == null ? "" : " Provider reference: " + event.refundReference() + ".";
        send(event.recipient(), "Refund processed: " + event.orderNumber(),
                "A refund of " + event.amount() + " " + event.currency() + " was processed for order " + event.orderNumber() + "." + reference);
    }

    private void send(String recipient, String subject, String body) {
        if (recipient == null || recipient.isBlank() || !emailSender.isReady()) return;
        try {
            emailSender.send(recipient, subject, body);
        } catch (RuntimeException exception) {
            LOGGER.warn("Transactional notification delivery failed for subject {}", subject);
        }
    }
}
