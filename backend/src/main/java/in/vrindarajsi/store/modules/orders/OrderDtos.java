package in.vrindarajsi.store.modules.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {
    private OrderDtos() { }

    public record OrderItemView(UUID id, String productName, String sku, String variant, long unitPriceMinor, long discountMinor, long taxMinor, int quantity) { }
    public record OrderView(UUID id, String orderNumber, String customerEmail, String customerPhone, OrderStatus orderStatus, PaymentStatus paymentStatus, String currency, long subtotalMinor, long discountMinor, long taxMinor, long shippingMinor, long totalMinor, Instant createdAt, List<OrderItemView> items) { }
    public record FulfillmentStatusRequest(@NotNull OrderStatus orderStatus, @Size(max = 300) String note) { }
    public record ReturnLineRequest(@NotNull UUID orderItemId, @Min(1) int quantity) { }
    public record ReturnRequestCreate(@NotNull UUID orderId, @NotBlank @Size(max = 500) String reason, @NotEmpty List<@Valid ReturnLineRequest> items) { }
    public record ReturnStatusRequest(@NotBlank @Pattern(regexp = "APPROVED|REJECTED|PICKUP_SCHEDULED|RECEIVED|CANCELLED") String status, @Size(max = 500) String note) { }
    public record ReturnLineView(UUID orderItemId, String productName, int quantity) { }
    public record ReturnView(UUID id, String orderNumber, String reason, String status, String currency, long eligibleRefundMinor, Instant createdAt, List<ReturnLineView> items) { }
    public record CheckoutSettingsRequest(@NotBlank @Pattern(regexp = "[A-Z]{3}") String currency, @NotNull @Min(0) @jakarta.validation.constraints.Max(10000) Integer taxRateBasisPoints, @NotNull Boolean pricesIncludeTax, @NotNull @Min(0) Long flatShippingMinor, @NotNull @Min(1) @jakarta.validation.constraints.Max(365) Integer returnWindowDays, boolean checkoutEnabled) { }
    public record CheckoutSettingsView(String currency, Integer taxRateBasisPoints, Boolean pricesIncludeTax, Long flatShippingMinor, Integer returnWindowDays, boolean checkoutEnabled) { }
    public record CheckoutAddress(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @jakarta.validation.constraints.Email @Size(max = 320) String email,
            @NotBlank @Pattern(regexp = "\\+?[1-9][0-9]{6,14}") String phone,
            @NotBlank @Size(max = 300) String addressLine,
            @NotBlank @Size(max = 120) String city,
            @NotBlank @Size(max = 120) String region,
            @NotBlank @Size(min = 3, max = 16) String postalCode,
            @NotBlank @Pattern(regexp = "[A-Z]{2}") String countryCode) { }
    public record CheckoutQuoteRequest(@NotNull UUID cartId, @NotNull @Valid CheckoutAddress address, @Size(max = 80) String couponCode) { }
    public record CheckoutQuoteView(UUID cartId, String currency, long subtotalMinor, long discountMinor, long taxMinor, long shippingMinor, long totalMinor, String couponCode, boolean taxIncludedInSubtotal, String message) { }
    public record PlaceOrderRequest(@NotNull UUID cartId, @NotNull @Valid CheckoutAddress address, @Size(max = 80) String couponCode) { }
    public record PlaceOrderView(UUID orderId, String orderNumber, String paymentProvider, String providerOrderId, String publicKeyId, String currency, long amountMinor, PaymentStatus paymentStatus) { }
    public record StockAdjustmentView(UUID variantId, String sku, int stockQuantity, int reservedQuantity, int availableQuantity) { }
}