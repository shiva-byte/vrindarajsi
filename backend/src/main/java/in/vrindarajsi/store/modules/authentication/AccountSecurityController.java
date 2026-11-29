package in.vrindarajsi.store.modules.authentication;

import in.vrindarajsi.store.modules.authentication.AccountSecurityDtos.EmailRequest;
import in.vrindarajsi.store.modules.authentication.AccountSecurityDtos.PasswordResetRequest;
import in.vrindarajsi.store.modules.authentication.AccountSecurityDtos.TokenRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AccountSecurityController {
    private final AccountSecurityService accountSecurity;
    public AccountSecurityController(AccountSecurityService accountSecurity) { this.accountSecurity = accountSecurity; }

    @PostMapping("/email/verification/request")
    public AuthDtos.MessageResponse requestVerification(@Valid @RequestBody EmailRequest request) { return accountSecurity.requestVerification(request.email()); }

    @PostMapping("/email/verification/confirm")
    public AuthDtos.MessageResponse confirmVerification(@Valid @RequestBody TokenRequest request) { return accountSecurity.verifyEmail(request.token()); }

    @PostMapping("/password/reset/request")
    public AuthDtos.MessageResponse requestReset(@Valid @RequestBody EmailRequest request) { return accountSecurity.requestPasswordReset(request.email()); }

    @PostMapping("/password/reset/confirm")
    public AuthDtos.MessageResponse confirmReset(@Valid @RequestBody PasswordResetRequest request) { return accountSecurity.resetPassword(request.token(), request.newPassword()); }
}