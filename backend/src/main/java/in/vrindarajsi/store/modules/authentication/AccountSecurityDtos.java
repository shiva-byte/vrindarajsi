package in.vrindarajsi.store.modules.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AccountSecurityDtos {
    private AccountSecurityDtos() { }
    public record EmailRequest(@NotBlank @Email @Size(max = 320) String email) { }
    public record TokenRequest(@NotBlank @Size(max = 128) String token) { }
    public record PasswordResetRequest(@NotBlank @Size(max = 128) String token, @NotBlank @Size(min = 12, max = 72) String newPassword) { }
}