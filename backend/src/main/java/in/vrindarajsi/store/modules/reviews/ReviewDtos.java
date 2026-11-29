package in.vrindarajsi.store.modules.reviews;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class ReviewDtos {
    private ReviewDtos() { }
    public record CreateRequest(@NotNull UUID orderItemId, @Min(1) @Max(5) short rating, @NotBlank @Size(max = 2000) String body) { }
    public record ModerationRequest(@NotNull ReviewStatus status) { }
    public record ReviewView(UUID id, String productSlug, String productName, String reviewer, short rating, String body, ReviewStatus status, boolean verifiedPurchase, Instant createdAt) { }
}