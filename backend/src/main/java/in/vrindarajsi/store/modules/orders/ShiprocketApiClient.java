package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import in.vrindarajsi.store.common.ApiException;

@Component
public class ShiprocketApiClient implements ShiprocketGateway {
    private static final String API_BASE = "https://apiv2.shiprocket.in/v1/external";
    private final RestClient restClient;
    private final String email;
    private final String password;
    private final String pickupLocation;
    private volatile String cachedToken;
    private volatile Instant tokenExpiresAt = Instant.EPOCH;

    public ShiprocketApiClient(RestClient.Builder builder,
            @Value("${integrations.shiprocket.api-email:}") String email,
            @Value("${integrations.shiprocket.api-password:}") String password,
            @Value("${integrations.shiprocket.pickup-location:}") String pickupLocation) {
        this.restClient = builder.baseUrl(API_BASE).build();
        this.email = email;
        this.password = password;
        this.pickupLocation = pickupLocation;
    }

    @Override
    public boolean isConfigured() {
        return !email.isBlank() && !password.isBlank() && !pickupLocation.isBlank();
    }

    @Override
    public ShipmentResult createAndAssign(ShipmentOrder order) {
        if (!isConfigured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Shiprocket credentials and pickup location are not configured.");
        try {
            JsonNode created = restClient.post().uri("/orders/create/adhoc").headers(headers -> headers.setBearerAuth(token()))
                    .body(orderBody(order)).retrieve().body(JsonNode.class);
            String shiprocketOrderId = created == null ? "" : created.path("order_id").asText("");
            String shipmentId = created == null ? "" : created.path("shipment_id").asText("");
            if (shiprocketOrderId.isBlank() || shipmentId.isBlank()) throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket returned an invalid order response.");

            JsonNode assigned = restClient.post().uri("/courier/assign/awb").headers(headers -> headers.setBearerAuth(token()))
                    .body(Map.of("shipment_id", shipmentId, "courier_id", order.courierId())).retrieve().body(JsonNode.class);
            JsonNode data = assigned == null ? null : assigned.path("response").path("data");
            if (data == null || data.isMissingNode()) data = assigned == null ? null : assigned.path("data");
            String awb = data == null ? "" : data.path("awb_code").asText("");
            String courier = data == null ? "" : data.path("courier_name").asText("");
            if (awb.isBlank()) throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket did not assign an airway bill.");
            return new ShipmentResult(shiprocketOrderId, shipmentId, awb, courier, "AWB_ASSIGNED");
        } catch (ApiException exception) {
            throw exception;
         } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket response could not be confirmed; reconcile the order before retrying.");
         }
    }

    @Override
    public PickupResult schedulePickup(String shipmentId) {
        requireConfigured();
        try {
            JsonNode response = restClient.post().uri("/courier/generate/pickup").headers(headers -> headers.setBearerAuth(token()))
                    .body(Map.of("shipment_id", java.util.List.of(providerId(shipmentId)))).retrieve().body(JsonNode.class);
            JsonNode success = response == null ? null : response.path("pickup_status");
            boolean accepted = success != null && (success.asInt(0) == 1 || success.asBoolean(false) || "PICKUP_SCHEDULED".equalsIgnoreCase(success.asText()));
            if (!accepted) throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket did not confirm pickup scheduling.");
            return new PickupResult("SCHEDULED", Instant.now().toString());
        } catch (ApiException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket pickup response could not be confirmed; reconcile before retrying.");
        }
    }

    @Override
    public String generateLabel(String shipmentId) {
        requireConfigured();
        try {
            JsonNode response = restClient.post().uri("/courier/generate/label").headers(headers -> headers.setBearerAuth(token()))
                    .body(Map.of("shipment_id", java.util.List.of(providerId(shipmentId)))).retrieve().body(JsonNode.class);
            String labelUrl = response == null ? "" : response.path("label_url").asText("");
            if (labelUrl.isBlank() && response != null) labelUrl = response.path("response").path("label_url").asText("");
            if (!labelUrl.startsWith("https://")) throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket returned no secure shipping label URL.");
            return labelUrl;
        } catch (ApiException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket label could not be retrieved.");
        }
    }

    private synchronized String token() {
        if (cachedToken != null && tokenExpiresAt.isAfter(Instant.now())) return cachedToken;
        try {
            JsonNode response = restClient.post().uri("/auth/login").body(Map.of("email", email, "password", password)).retrieve().body(JsonNode.class);
            String token = response == null ? "" : response.path("token").asText("");
            if (token.isBlank()) throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket authentication returned no access token.");
            cachedToken = token;
            tokenExpiresAt = Instant.now().plus(9, ChronoUnit.DAYS);
            return token;
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Shiprocket authentication is unavailable.");
        }
    }

    private Map<String, Object> orderBody(ShipmentOrder order) {
        return Map.ofEntries(
        Map.entry("order_id", order.orderNumber()),
        Map.entry("order_date", order.orderDate()),
        Map.entry("pickup_location", pickupLocation),
        Map.entry("billing_customer_name", order.customerName()),
        Map.entry("billing_last_name", order.customerLastName()),
        Map.entry("billing_address", order.addressLine()),
        Map.entry("billing_city", order.city()),
        Map.entry("billing_pincode", order.postalCode()),
        Map.entry("billing_state", order.region()),
        Map.entry("billing_country", order.countryCode()),
        Map.entry("billing_email", order.email()),
        Map.entry("billing_phone", order.phone()),
        Map.entry("shipping_is_billing", true),
        Map.entry("order_items", order.items().stream().map(item -> Map.of(
            "name", item.name(), "sku", item.sku(), "units", item.quantity(), "selling_price", item.unitPrice(),
            "discount", item.discount(), "tax", item.tax())).toList()),
        Map.entry("payment_method", "Prepaid"),
        Map.entry("sub_total", order.subtotal()),
                Map.entry("shipping_charges", order.shipping()),
        Map.entry("giftwrap_charges", 0),
        Map.entry("transaction_charges", 0),
                Map.entry("total_discount", order.discount()),
        Map.entry("length", order.length()),
        Map.entry("breadth", order.breadth()),
        Map.entry("height", order.height()),
        Map.entry("weight", order.weight()));
    }

    private void requireConfigured() {
        if (!isConfigured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Shiprocket credentials and pickup location are not configured.");
    }

    private Object providerId(String shipmentId) {
        try { return Long.parseLong(shipmentId); }
        catch (NumberFormatException exception) { return shipmentId; }
    }
}
