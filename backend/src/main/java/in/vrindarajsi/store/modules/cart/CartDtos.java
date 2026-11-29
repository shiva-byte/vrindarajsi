package in.vrindarajsi.store.modules.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CartDtos {
    private CartDtos() { }

    public record AddItemRequest(@NotNull UUID variantId, @Min(1) @Max(100) int quantity) { }
    public record QuantityRequest(@Min(1) @Max(100) int quantity) { }
    public record CartItemView(UUID id, UUID variantId, String productName, String sku, String size, String color, String imageUrl, String imageAlt, long unitPriceMinor, String currency, int quantity, int availableQuantity) { }
    public record CartView(UUID id, List<CartItemView> items, int itemCount, long subtotalMinor, String currency, Instant expiresAt) { }
}