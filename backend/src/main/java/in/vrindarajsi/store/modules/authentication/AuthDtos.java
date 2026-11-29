package in.vrindarajsi.store.modules.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() { }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotBlank @Size(min = 2, max = 160) String displayName) { }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) { }
    public record RefreshRequest(@NotBlank String refreshToken) { }
    public record LogoutRequest(@NotBlank String refreshToken) { }
    public record UserView(UUID id, String email, String displayName, UserRole role, boolean emailVerified) { }
    public record TokenResponse(String accessToken, @JsonIgnore String refreshToken, String tokenType, Instant accessTokenExpiresAt, UserView user) { }
    public record MessageResponse(boolean success, String message) { }
}