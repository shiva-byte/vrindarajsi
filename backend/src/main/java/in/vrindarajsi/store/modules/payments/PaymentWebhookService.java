package in.vrindarajsi.store.modules.payments;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.orders.CommerceOrder;
import in.vrindarajsi.store.modules.orders.OrderItemRepository;
import in.vrindarajsi.store.modules.orders.OrderItemSnapshot;
import in.vrindarajsi.store.modules.orders.PaymentRecord;
import in.vrindarajsi.store.modules.orders.PaymentRecordRepository;
import in.vrindarajsi.store.modules.orders.PaymentStatus;
import in.vrindarajsi.store.modules.orders.RefundService;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.OrderPaid;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentWebhookService {
    private static final String PROVIDER = "RAZORPAY";
    private final PaymentGateway gateway;
    private final ProcessedWebhookRepository processed;
    private final PaymentRecordRepository payments;
    private final OrderItemRepository orderItems;
    private final ObjectMapper objectMapper;
    private final RefundService refunds;
    private final ApplicationEventPublisher events;

        @Autowired
        public PaymentWebhookService(PaymentGateway gateway, ProcessedWebhookRepository processed, PaymentRecordRepository payments,
                OrderItemRepository orderItems, ObjectMapper objectMapper, RefundService refunds, ApplicationEventPublisher events) {
        this.gateway = gateway;
        this.processed = processed;
        this.payments = payments;
        this.orderItems = orderItems;
        this.objectMapper = objectMapper;
        this.refunds = refunds;
        this.events = events;
    }

    PaymentWebhookService(PaymentGateway gateway, ProcessedWebhookRepository processed, PaymentRecordRepository payments,
            OrderItemRepository orderItems, ObjectMapper objectMapper, RefundService refunds) {
        this(gateway, processed, payments, orderItems, objectMapper, refunds, null);
    }

    PaymentWebhookService(PaymentGateway gateway, ProcessedWebhookRepository processed, PaymentRecordRepository payments,
            OrderItemRepository orderItems, ObjectMapper objectMapper) {
        this(gateway, processed, payments, orderItems, objectMapper, null);
    }

    @Transactional
    public void process(String eventId, String signature, String payload) {
        if (eventId == null || eventId.isBlank() || eventId.length() > 160) throw new ApiException(HttpStatus.BAD_REQUEST, "A valid provider event id is required.");
        if (!gateway.verifyWebhook(payload, signature)) throw new ApiException(HttpStatus.UNAUTHORIZED, "Payment webhook signature is invalid.");
        if (processed.existsByProviderAndEventId(PROVIDER, eventId)) return;

        JsonNode root = parse(payload);
        String event = root.path("event").asText();
        if (event.startsWith("refund.")) {
            refunds.processWebhook(root);
            processed.saveAndFlush(new ProcessedWebhook(PROVIDER, eventId));
            return;
        }
        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        String providerOrderId = paymentEntity.path("order_id").asText("");
        String providerPaymentId = paymentEntity.path("id").asText("");
        if (providerOrderId.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "Payment event does not include a provider order reference.");

        PaymentRecord payment = payments.findByProviderAndProviderReference(PROVIDER, providerOrderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment order was not found."));
        CommerceOrder order = payment.getOrder();
        if (event.equals("payment.captured")) {
            if (paymentEntity.path("amount").asLong(-1) != payment.getAmountMinor() || !paymentEntity.path("currency").asText("").equals(payment.getCurrency())) {
                throw new ApiException(HttpStatus.CONFLICT, "Payment amount or currency does not match the order.");
            }
            if (order.getPaymentStatus() != PaymentStatus.PAID) {
                payment.updateProviderStatus(PaymentStatus.PAID, providerPaymentId);
                order.markPaymentPaid();
                String recipient = order.getCustomer() == null ? order.getGuestEmail() : order.getCustomer().getEmail();
                if (events != null) events.publishEvent(new OrderPaid(recipient, order.getOrderNumber(),
                    java.math.BigDecimal.valueOf(order.getTotalMinor()).movePointLeft(2).setScale(2).toPlainString(), order.getCurrency()));
                for (OrderItemSnapshot item : orderItems.findAllByOrderId(order.getId())) {
                    ProductVariant variant = item.getVariant();
                    if (variant != null) variant.completeSale(item.getQuantity());
                }
            }
        } else if (event.equals("payment.failed")) {
            if (order.getPaymentStatus() == PaymentStatus.PENDING) {
                payment.updateProviderStatus(PaymentStatus.FAILED, providerPaymentId);
                order.markPaymentFailed();
                for (OrderItemSnapshot item : orderItems.findAllByOrderId(order.getId())) {
                    ProductVariant variant = item.getVariant();
                    if (variant != null && variant.getReservedQuantity() >= item.getQuantity()) variant.release(item.getQuantity());
                }
            }
        }
        processed.saveAndFlush(new ProcessedWebhook(PROVIDER, eventId));
    }

    private JsonNode parse(String payload) {
        try { return objectMapper.readTree(payload); }
        catch (IOException exception) { throw new ApiException(HttpStatus.BAD_REQUEST, "Payment webhook payload is invalid."); }
    }
}