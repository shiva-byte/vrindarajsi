package in.vrindarajsi.store.modules.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class CatalogDtos {
    private CatalogDtos() { }

    public record CategoryRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") @Size(max = 140) String slug,
            @Size(max = 2000) String description,
            boolean visible,
            @Min(0) int sortOrder) { }

    public record CategoryView(UUID id, String name, String slug, String description, boolean visible, int sortOrder) { }

    public record CollectionRequest(
            @NotBlank @Size(max = 140) String name,
            @NotBlank @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") @Size(max = 160) String slug,
            @Size(max = 2000) String description,
            @NotNull CollectionStatus status,
            boolean featuredOnHomepage) { }

    public record CollectionView(UUID id, String name, String slug, String description, CollectionStatus status, boolean featuredOnHomepage) { }

    public record VariantRequest(
            @NotBlank @Size(max = 80) String sku,
            @Size(max = 32) String size,
            @Size(max = 80) String color,
            @Size(max = 120) String fabric,
            @Min(0) long mrpMinor,
            @Min(0) long sellingPriceMinor,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
            @Min(0) int stockQuantity,
            @Min(0) int lowStockThreshold) { }

    public record MediaRequest(
            @NotBlank @Size(max = 2000) String mediaUrl,
            @NotNull MediaType mediaType,
            @Size(max = 300) String altText,
            @Min(0) int sortOrder,
            boolean rightsConfirmed) { }

    public record ProductRequest(
            @NotNull UUID categoryId,
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") @Size(max = 220) String slug,
            @Size(max = 500) String shortDescription,
            @Size(max = 12000) String description,
            @Size(max = 300) String fabricComposition,
            @Size(max = 500) String setContents,
            @Size(max = 6000) String fitGuide,
            @Size(max = 3000) String careInstructions,
            @Size(max = 300) String patternDetails,
            @NotNull ProductStatus status,
            boolean featured,
            @NotEmpty List<@Valid VariantRequest> variants,
            @NotNull List<@Valid MediaRequest> media,
            @NotNull List<UUID> collectionIds) { }

        public record VariantView(UUID id, String sku, String size, String color, String fabric, long mrpMinor, long sellingPriceMinor, String currency, int availableQuantity, int lowStockThreshold, boolean active) { }
    public record MediaView(UUID id, String mediaUrl, MediaType mediaType, String altText, int sortOrder) { }
    public record ProductView(UUID id, String name, String slug, String shortDescription, String description, String fabricComposition, String setContents, String fitGuide, String careInstructions, String patternDetails, ProductStatus status, boolean featured, CategoryView category, List<CollectionView> collections, List<VariantView> variants, List<MediaView> media) { }
    public record PageView<T>(List<T> items, int page, int pageSize, long totalItems, int totalPages) { }
    public record StockAdjustmentRequest(@Min(-100000) @jakarta.validation.constraints.Max(100000) int quantityDelta, @NotBlank @Size(max = 300) String reason) { }
        public record VariantAvailability(@NotBlank @Size(max = 80) String sku, @Size(max = 32) String size, boolean active) { }
        public record VariantAvailabilityRequest(@NotEmpty List<@Valid VariantAvailability> variants) { }
}