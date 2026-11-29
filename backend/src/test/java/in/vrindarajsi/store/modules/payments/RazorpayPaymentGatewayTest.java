package in.vrindarajsi.store.modules.payments;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class RazorpayPaymentGatewayTest {
    @Test
    void acceptsOnlyMatchingWebhookHmac() throws Exception {
        String payload = "{\"event\":\"payment.captured\"}";
        String secret = "test-webhook-secret";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String validSignature = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        RazorpayPaymentGateway gateway = new RazorpayPaymentGateway(RestClient.builder(), "key-id", "key-secret", secret);

        assertTrue(gateway.verifyWebhook(payload, validSignature));
        assertFalse(gateway.verifyWebhook(payload, "00".repeat(32)));
        assertFalse(gateway.verifyWebhook(payload, null));
    }

    @Test
    void requiresProviderCredentialsBeforeCreatingOrders() {
        RazorpayPaymentGateway gateway = new RazorpayPaymentGateway(RestClient.builder(), "", "", "");

        assertFalse(gateway.isConfigured());
    }

    @Test
    void createsRefundUsingProviderIdempotencyHeaderAndValidatesResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        String idempotencyKey = "refund-test-key-123";
        server.expect(requestTo("https://api.razorpay.com/v1/payments/pay_test_123/refund"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Refund-Idempotency", idempotencyKey))
                .andRespond(withSuccess("""
                        {"id":"rfnd_test_1","payment_id":"pay_test_123","amount":2500,"currency":"INR","status":"pending"}
                        """, MediaType.APPLICATION_JSON));
        RazorpayPaymentGateway gateway = new RazorpayPaymentGateway(builder, "key-id", "key-secret", "webhook-secret");

        RefundGateway.Refund refund = gateway.createRefund("pay_test_123", 2500, "INR", idempotencyKey, "VR-TEST-1", "return-test-1");

        assertEquals("rfnd_test_1", refund.providerRefundId());
        assertEquals("pending", refund.status());
        server.verify();
    }
}