package in.vrindarajsi.store.modules.orders;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class RefundDtos {
    private RefundDtos() { }
    public record CreateRequest(@NotNull @Positive Long amountMinor, boolean finalForReturn,
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{10,40}") String idempotencyKey, @Size(max = 500) String note) { }
    public record RefundView(UUID id, UUID returnRequestId, String orderNumber, String providerReference,
            long amountMinor, String currency, RefundStatus status, boolean finalForReturn, String note, Instant createdAt) { }
}