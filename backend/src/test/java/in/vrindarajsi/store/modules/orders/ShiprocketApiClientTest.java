package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ShiprocketApiClientTest {
    @Test
    void authenticatesCreatesOrderAndAssignsRequestedCourier() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://apiv2.shiprocket.in/v1/external/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.email").value("api@example.test"))
                .andRespond(withSuccess("{\"token\":\"token-1\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://apiv2.shiprocket.in/v1/external/orders/create/adhoc"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-1"))
                .andExpect(jsonPath("$.order_id").value("VR-TEST-1"))
                .andExpect(jsonPath("$.pickup_location").value("Main Warehouse"))
                .andExpect(jsonPath("$.order_items[0].sku").value("SKU-1"))
                .andRespond(withSuccess("{\"order_id\":1234,\"shipment_id\":5678}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://apiv2.shiprocket.in/v1/external/courier/assign/awb"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-1"))
                .andExpect(jsonPath("$.shipment_id").value("5678"))
                .andExpect(jsonPath("$.courier_id").value(12))
                .andRespond(withSuccess("{\"response\":{\"data\":{\"awb_code\":\"AWB-1\",\"courier_name\":\"Courier One\"}}}", MediaType.APPLICATION_JSON));
        ShiprocketApiClient client = new ShiprocketApiClient(builder, "api@example.test", "shiprocket-secret", "Main Warehouse");
        ShiprocketGateway.ShipmentOrder order = new ShiprocketGateway.ShipmentOrder("VR-TEST-1", "2026-11-01 10:00",
                "Customer", "Name", "12 Test Street", "Mumbai", "400001", "Maharashtra", "IN", "customer@example.test", "+919876543210",
                List.of(new ShiprocketGateway.ShipmentLine("Test product", "SKU-1", 1, new BigDecimal("20.00"), BigDecimal.ZERO, BigDecimal.ZERO)),
                new BigDecimal("20.00"), new BigDecimal("1.00"), BigDecimal.ZERO, new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("5"), new BigDecimal("0.5"), 12);

        ShiprocketGateway.ShipmentResult result = client.createAndAssign(order);

        assertEquals("1234", result.shiprocketOrderId());
        assertEquals("5678", result.shipmentId());
        assertEquals("AWB-1", result.awb());
        assertEquals("Courier One", result.courierName());
        server.verify();
    }

        @Test
        void schedulesPickupAndRetrievesSecureLabelForProviderShipmentId() {
                RestClient.Builder builder = RestClient.builder();
                MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
                server.expect(requestTo("https://apiv2.shiprocket.in/v1/external/auth/login"))
                                .andRespond(withSuccess("{\"token\":\"token-2\"}", MediaType.APPLICATION_JSON));
                server.expect(requestTo("https://apiv2.shiprocket.in/v1/external/courier/generate/pickup"))
                                .andExpect(method(HttpMethod.POST))
                                .andExpect(header("Authorization", "Bearer token-2"))
                                .andExpect(jsonPath("$.shipment_id[0]").value(5678))
                                .andRespond(withSuccess("{\"pickup_status\":1}", MediaType.APPLICATION_JSON));
                server.expect(requestTo("https://apiv2.shiprocket.in/v1/external/courier/generate/label"))
                                .andExpect(method(HttpMethod.POST))
                                .andExpect(jsonPath("$.shipment_id[0]").value(5678))
                                .andRespond(withSuccess("{\"label_url\":\"https://labels.example.test/1.pdf\"}", MediaType.APPLICATION_JSON));
                ShiprocketApiClient client = new ShiprocketApiClient(builder, "api@example.test", "shiprocket-secret", "Main Warehouse");

                ShiprocketGateway.PickupResult pickup = client.schedulePickup("5678");
                String label = client.generateLabel("5678");

                assertEquals("SCHEDULED", pickup.status());
                assertEquals("https://labels.example.test/1.pdf", label);
                server.verify();
        }
}