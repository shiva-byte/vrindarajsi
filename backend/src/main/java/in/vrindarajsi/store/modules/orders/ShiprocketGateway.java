package in.vrindarajsi.store.modules.orders;

import java.math.BigDecimal;
import java.util.List;

public interface ShiprocketGateway {
    boolean isConfigured();
    ShipmentResult createAndAssign(ShipmentOrder order);
    PickupResult schedulePickup(String shipmentId);
    String generateLabel(String shipmentId);

    record ShipmentOrder(String orderNumber, String orderDate, String customerName, String customerLastName,
            String addressLine, String city, String postalCode, String region, String countryCode, String email, String phone,
            List<ShipmentLine> items, BigDecimal subtotal, BigDecimal discount, BigDecimal shipping, BigDecimal length, BigDecimal breadth, BigDecimal height, BigDecimal weight, int courierId) { }
    record ShipmentLine(String name, String sku, int quantity, BigDecimal unitPrice, BigDecimal discount, BigDecimal tax) { }
    record ShipmentResult(String shiprocketOrderId, String shipmentId, String awb, String courierName, String status) { }
    record PickupResult(String status, String scheduledAt) { }
}
