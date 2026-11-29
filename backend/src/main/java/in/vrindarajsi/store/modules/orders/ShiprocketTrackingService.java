package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.payments.ProcessedWebhook;
import in.vrindarajsi.store.modules.payments.ProcessedWebhookRepository;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.ShipmentUpdated;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShiprocketTrackingService {
    private static final String PROVIDER = "SHIPROCKET";
    private final ShipmentRepository shipments;
    private final ProcessedWebhookRepository processed;
    private final ObjectMapper objectMapper;
    private final String webhookToken;
        private final ApplicationEventPublisher events;

        @Autowired
    public ShiprocketTrackingService(ShipmentRepository shipments, ProcessedWebhookRepository processed, ObjectMapper objectMapper,
            @Value("${integrations.shiprocket.webhook-token:}") String webhookToken, ApplicationEventPublisher events) {
        this.shipments = shipments;
        this.processed = processed;
        this.objectMapper = objectMapper;
        this.webhookToken = webhookToken;
        this.events = events;
    }

    ShiprocketTrackingService(ShipmentRepository shipments, ProcessedWebhookRepository processed, ObjectMapper objectMapper, String webhookToken) {
        this(shipments, processed, objectMapper, webhookToken, null);
    }

    @Transactional
    public void process(String suppliedToken, String rawPayload) {
        if (webhookToken.isBlank() || suppliedToken == null || !MessageDigest.isEqual(webhookToken.getBytes(StandardCharsets.UTF_8), suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Shipping webhook token is invalid.");
        }
        JsonNode payload = parse(rawPayload);
        String eventId = digest(rawPayload);
        if (processed.existsByProviderAndEventId(PROVIDER, eventId)) return;
        String shiprocketOrderId = payload.path("sr_order_id").asText("");
        String awb = payload.path("awb").asText("");
        Shipment shipment = (shiprocketOrderId.isBlank() ? java.util.Optional.<Shipment>empty() : shipments.findByProviderAndProviderReference(PROVIDER, shiprocketOrderId))
                .or(() -> awb.isBlank() ? java.util.Optional.empty() : shipments.findFirstByProviderAndTrackingNumber(PROVIDER, awb))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shipment was not found."));

        String status = payload.path("shipment_status").asText(payload.path("current_status").asText("UNKNOWN"))
                .trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
        if (status.length() > 32) status = status.substring(0, 32);
        String previousStatus = shipment.getStatus();
        ArrayNode trackingEvents = existingEvents(shipment.getTrackingEvents());
        JsonNode scans = payload.path("scans");
        if (scans.isArray()) for (JsonNode scan : scans) trackingEvents.add(scan.deepCopy());
        while (trackingEvents.size() > 100) trackingEvents.remove(0);
        shipment.updateTracking(awb, status, write(trackingEvents));
        if (events != null && !status.equals(previousStatus)) {
            String recipient = shipment.getOrder().getCustomer() == null ? shipment.getOrder().getGuestEmail() : shipment.getOrder().getCustomer().getEmail();
            events.publishEvent(new ShipmentUpdated(recipient, shipment.getOrder().getOrderNumber(), status, awb));
        }
        processed.saveAndFlush(new ProcessedWebhook(PROVIDER, eventId));
    }

    private JsonNode parse(String payload) {
        try { return objectMapper.readTree(payload); }
        catch (JsonProcessingException exception) { throw new ApiException(HttpStatus.BAD_REQUEST, "Shipping webhook payload is invalid."); }
    }

    private ArrayNode existingEvents(String json) {
        try {
            JsonNode parsed = objectMapper.readTree(json);
            if (parsed instanceof ArrayNode array) return array.deepCopy();
        } catch (JsonProcessingException ignored) {
            return objectMapper.createArrayNode();
        }
        return objectMapper.createArrayNode();
    }

    private String write(ArrayNode events) {
        try { return objectMapper.writeValueAsString(events); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("Shipment tracking events could not be serialized.", exception); }
    }

    private String digest(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception); }
    }
}