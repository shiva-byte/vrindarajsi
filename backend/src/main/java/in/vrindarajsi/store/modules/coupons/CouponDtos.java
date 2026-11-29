package in.vrindarajsi.store.modules.coupons;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class CouponDtos {
    private CouponDtos() { }

    public record CouponRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{3,80}") String code, @NotNull CouponType couponType,
            @Min(0) long valueMinor, @Min(0) long minimumCartMinor, @Min(0) Long maximumDiscountMinor,
            @Min(1) Integer usageLimit, Instant startsAt, Instant expiresAt, boolean active) { }
    public record CouponView(UUID id, String code, CouponType couponType, long valueMinor, long minimumCartMinor,
            Long maximumDiscountMinor, Integer usageLimit, int usedCount, Instant startsAt, Instant expiresAt, boolean active) { }
    public record ValidateCouponRequest(@NotNull UUID cartId, @NotBlank @Size(max = 80) String code) { }
    public record CouponQuote(String code, long discountMinor, boolean freeShipping, String currency, String message) { }
}