package in.vrindarajsi.store.modules.notifications;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.modules.authentication.TransactionalEmailSender;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.OrderPaid;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.RefundProcessed;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.ShipmentUpdated;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CommerceNotificationListenerTest {
    @Mock private TransactionalEmailSender emailSender;
    private CommerceNotificationListener listener;

    @BeforeEach
    void setUp() { listener = new CommerceNotificationListener(emailSender); }

    @Test
    void sendsOrderShipmentAndRefundMessagesOnlyWhenEnabled() {
        when(emailSender.isReady()).thenReturn(true);

        listener.orderPaid(new OrderPaid("customer@example.test", "VR-1", "25.00", "INR"));
        listener.shipmentUpdated(new ShipmentUpdated("customer@example.test", "VR-1", "IN_TRANSIT", "AWB-1"));
        listener.refundProcessed(new RefundProcessed("customer@example.test", "VR-1", "25.00", "INR", "rfnd-1"));

        verify(emailSender).send("customer@example.test", "Order confirmed: VR-1", "Payment for order VR-1 has been confirmed. Total: 25.00 INR.");
        verify(emailSender).send("customer@example.test", "Shipment update: VR-1", "Shipment for order VR-1 is now IN TRANSIT. Tracking number: AWB-1.");
        verify(emailSender).send("customer@example.test", "Refund processed: VR-1", "A refund of 25.00 INR was processed for order VR-1. Provider reference: rfnd-1.");
    }

    @Test
    void skipsDeliveryWhenSesIsDisabledOrRecipientIsMissing() {
        when(emailSender.isReady()).thenReturn(false);

        listener.orderPaid(new OrderPaid("customer@example.test", "VR-2", "10.00", "INR"));
        listener.refundProcessed(new RefundProcessed(null, "VR-2", "10.00", "INR", null));

        verify(emailSender, never()).send(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }
}