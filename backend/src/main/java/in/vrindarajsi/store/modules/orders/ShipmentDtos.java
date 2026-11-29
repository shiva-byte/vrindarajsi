package in.vrindarajsi.store.modules.orders;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ShipmentDtos {
    private ShipmentDtos() { }
    public record CreateRequest(@Min(1) int courierId,
            @DecimalMin("0.01") @DecimalMax("999.99") BigDecimal lengthCm,
            @DecimalMin("0.01") @DecimalMax("999.99") BigDecimal breadthCm,
            @DecimalMin("0.01") @DecimalMax("999.99") BigDecimal heightCm,
            @DecimalMin("0.01") @DecimalMax("999.99") BigDecimal weightKg) { }
    public record ShipmentView(UUID id, UUID orderId, String orderNumber, String provider, String providerReference,
            String providerShipmentId, String trackingNumber, String status, String pickupStatus, Instant pickupScheduledAt,
            String labelUrl, Instant createdAt) { }
}