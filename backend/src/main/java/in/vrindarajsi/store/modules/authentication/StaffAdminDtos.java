package in.vrindarajsi.store.modules.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class StaffAdminDtos {
    private StaffAdminDtos() { }
    public record CreateStaffRequest(@NotBlank @Email @Size(max = 320) String email, @NotBlank @Size(min = 12, max = 72) String password, @NotBlank @Size(min = 2, max = 160) String displayName, @NotNull UserRole role) { }
    public record RoleRequest(@NotNull UserRole role) { }
    public record StaffView(UUID id, String email, String displayName, UserRole role, boolean active, Instant createdAt) { }
}