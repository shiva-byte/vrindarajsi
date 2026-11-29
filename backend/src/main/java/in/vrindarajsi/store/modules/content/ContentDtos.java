package in.vrindarajsi.store.modules.content;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class ContentDtos {
    private ContentDtos() { }
    public record SectionRequest(@NotBlank @Pattern(regexp = "[a-z0-9][a-z0-9_-]{1,79}") String sectionKey, @NotBlank @Size(max = 180) String title, @NotNull Map<String, Object> content, boolean visible, @Min(0) int sortOrder) { }
    public record SectionView(UUID id, String sectionKey, String title, Map<String, Object> content, boolean visible, int sortOrder, Instant updatedAt) { }
}