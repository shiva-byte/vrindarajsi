package in.vrindarajsi.store.modules.customer;

import in.vrindarajsi.store.modules.authentication.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class CustomerDtos {
    private CustomerDtos() { }

    public record ProfileUpdate(@NotBlank @Size(min = 2, max = 160) String displayName) { }
    public record ProfileView(UUID id, String email, String displayName, UserRole role, boolean emailVerified) { }
    public record AddressRequest(@NotBlank @Size(max = 160) String recipientName, @NotBlank @Pattern(regexp = "\\+?[1-9][0-9]{6,14}") String phone,
            @NotBlank @Size(max = 300) String addressLine, @NotBlank @Size(max = 120) String city, @NotBlank @Size(max = 120) String region,
            @NotBlank @Size(min = 3, max = 16) String postalCode, @NotBlank @Pattern(regexp = "[A-Z]{2}") String countryCode, boolean defaultAddress) { }
    public record AddressView(UUID id, String recipientName, String phone, String addressLine, String city, String region, String postalCode, String countryCode, boolean defaultAddress, Instant createdAt) { }
    public record WishlistAddRequest(@NotNull UUID variantId) { }
    public record WishlistItemView(UUID variantId, String productName, String productSlug, String sku, String size, String color, long sellingPriceMinor, String currency, int availableQuantity, String imageUrl, String imageAlt) { }
}