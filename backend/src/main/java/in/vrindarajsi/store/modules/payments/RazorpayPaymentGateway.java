package in.vrindarajsi.store.modules.payments;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import in.vrindarajsi.store.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RazorpayPaymentGateway implements PaymentGateway, RefundGateway {
    private static final String API_BASE = "https://api.razorpay.com/v1";
    private final RestClient restClient;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;

    public RazorpayPaymentGateway(
            RestClient.Builder restClientBuilder,
            @Value("${integrations.razorpay.key-id:}") String keyId,
            @Value("${integrations.razorpay.key-secret:}") String keySecret,
            @Value("${integrations.razorpay.webhook-secret:}") String webhookSecret) {
        this.restClient = restClientBuilder.baseUrl(API_BASE).build();
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
    }

    @Override
    public boolean isConfigured() {
        return !keyId.isBlank() && !keySecret.isBlank() && !webhookSecret.isBlank();
    }

    @Override
    public PaymentOrder createOrder(String receipt, long amountMinor, String currency, String idempotencyKey) {
        requireConfigured();
        try {
            JsonNode response = restClient.post()
                    .uri("/orders")
                    .headers(headers -> headers.setBasicAuth(keyId, keySecret))
                    .body(Map.of("amount", amountMinor, "currency", currency, "receipt", receipt))
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null || !response.hasNonNull("id")) throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment provider returned an invalid response.");
            return new PaymentOrder(response.path("id").asText(), amountMinor, currency);
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment provider is temporarily unavailable.");
        }
    }

    @Override
    public Refund createRefund(String paymentId, long amountMinor, String currency, String idempotencyKey, String orderNumber, String returnRequestId) {
        requireConfigured();
        if (paymentId == null || paymentId.isBlank() || amountMinor < 1 || !idempotencyKey.matches("[A-Za-z0-9_-]{10,40}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Refund payment, amount, or idempotency key is invalid.");
        }
        try {
            JsonNode response = restClient.post()
                    .uri("/payments/{paymentId}/refund", paymentId)
                    .headers(headers -> {
                        headers.setBasicAuth(keyId, keySecret);
                        headers.set("X-Refund-Idempotency", idempotencyKey);
                    })
                    .body(Map.of("amount", amountMinor, "speed", "normal", "receipt", idempotencyKey,
                            "notes", Map.of("order_number", orderNumber, "return_request_id", returnRequestId, "idempotency_key", idempotencyKey)))
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null || !response.hasNonNull("id") || !response.path("payment_id").asText().equals(paymentId)
                    || response.path("amount").asLong(-1) != amountMinor || !response.path("currency").asText().equals(currency)
                    || !java.util.Set.of("pending", "processed", "failed").contains(response.path("status").asText())) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment provider returned an invalid refund response.");
            }
            return new Refund(response.path("id").asText(), paymentId, amountMinor, currency, response.path("status").asText());
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Refund provider response could not be confirmed; reconcile before retrying.");
        }
    }

    @Override
    public boolean verifyWebhook(String payload, String signature) {
        if (webhookSecret.isBlank() || signature == null || signature.isBlank()) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), signature.getBytes(StandardCharsets.US_ASCII));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is required by the Java runtime.", exception);
        }
    }

    @Override
    public String publicKeyId() { return keyId; }

    private void requireConfigured() {
        if (!isConfigured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Razorpay is not configured.");
    }
}