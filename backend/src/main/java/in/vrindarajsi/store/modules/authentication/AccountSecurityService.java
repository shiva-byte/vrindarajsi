package in.vrindarajsi.store.modules.authentication;

import in.vrindarajsi.store.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class AccountSecurityService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AccountSecurityService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String GENERIC_RESET_MESSAGE = "If email delivery is enabled and an active account matches, a password reset link will be sent.";
    private static final String GENERIC_VERIFICATION_MESSAGE = "If email delivery is enabled and the account needs verification, a verification link will be sent.";

    private final AppUserRepository users;
    private final AccountActionTokenRepository tokens;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TransactionalEmailSender emailSender;
    private final String storefrontBaseUrl;
    private final long verificationHours;
    private final long resetMinutes;

    public AccountSecurityService(AppUserRepository users, AccountActionTokenRepository tokens, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, TransactionalEmailSender emailSender,
            @Value("${integrations.email.storefront-base-url:http://localhost:3000}") String storefrontBaseUrl,
            @Value("${app.security.verification-token-hours:24}") long verificationHours,
            @Value("${app.security.reset-token-minutes:30}") long resetMinutes) {
        this.users = users;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.storefrontBaseUrl = storefrontBaseUrl;
        this.verificationHours = verificationHours;
        this.resetMinutes = resetMinutes;
    }

    @Transactional
    public void sendVerificationIfConfigured(AppUser user) {
        if (emailSender.isReady() && !user.isEmailVerified()) sendSafely(user, AccountTokenPurpose.EMAIL_VERIFICATION);
    }

    @Transactional
    public AuthDtos.MessageResponse requestVerification(String email) {
        if (!emailSender.isReady()) return new AuthDtos.MessageResponse(true, GENERIC_VERIFICATION_MESSAGE);
        users.findByEmailIgnoreCase(normalize(email)).filter(AppUser::isActive).filter(user -> !user.isEmailVerified())
            .ifPresent(user -> sendSafely(user, AccountTokenPurpose.EMAIL_VERIFICATION));
        return new AuthDtos.MessageResponse(true, GENERIC_VERIFICATION_MESSAGE);
    }

    @Transactional
    public AuthDtos.MessageResponse verifyEmail(String rawToken) {
        AccountActionToken token = findUsable(rawToken, AccountTokenPurpose.EMAIL_VERIFICATION);
        token.markUsed(Instant.now());
        token.getUser().verifyEmail();
        return new AuthDtos.MessageResponse(true, "Email address verified.");
    }

    @Transactional
    public AuthDtos.MessageResponse requestPasswordReset(String email) {
        if (!emailSender.isReady()) return new AuthDtos.MessageResponse(true, GENERIC_RESET_MESSAGE);
        users.findByEmailIgnoreCase(normalize(email)).filter(AppUser::isActive)
            .ifPresent(user -> sendSafely(user, AccountTokenPurpose.PASSWORD_RESET));
        return new AuthDtos.MessageResponse(true, GENERIC_RESET_MESSAGE);
    }

    @Transactional
    public AuthDtos.MessageResponse resetPassword(String rawToken, String newPassword) {
        AccountActionToken token = findUsable(rawToken, AccountTokenPurpose.PASSWORD_RESET);
        AppUser user = token.getUser();
        if (!user.isActive()) throw invalidToken();
        token.markUsed(Instant.now());
        user.updatePasswordHash(passwordEncoder.encode(newPassword));
        refreshTokens.revokeAllForUser(user.getId(), Instant.now());
        return new AuthDtos.MessageResponse(true, "Password has been reset. Sign in with your new password.");
    }

    private void issueAndSend(AppUser user, AccountTokenPurpose purpose) {
        tokens.deleteAllByUserIdAndPurposeAndUsedAtIsNull(user.getId(), purpose);
        byte[] rawBytes = new byte[32];
        RANDOM.nextBytes(rawBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);
        long ttl = purpose == AccountTokenPurpose.EMAIL_VERIFICATION ? verificationHours : resetMinutes;
        ChronoUnit unit = purpose == AccountTokenPurpose.EMAIL_VERIFICATION ? ChronoUnit.HOURS : ChronoUnit.MINUTES;
        tokens.save(new AccountActionToken(user, hashToken(rawToken), purpose, Instant.now().plus(ttl, unit)));
        String mode = purpose == AccountTokenPurpose.EMAIL_VERIFICATION ? "verify-email" : "reset-password";
        String link = UriComponentsBuilder.fromUriString(storefrontBaseUrl.replaceAll("/+$", ""))
                .path("/account").queryParam("mode", mode).queryParam("token", rawToken).build().encode().toUriString();
        String subject = purpose == AccountTokenPurpose.EMAIL_VERIFICATION ? "Verify your vrindarajsi email" : "Reset your vrindarajsi password";
        String body = purpose == AccountTokenPurpose.EMAIL_VERIFICATION
                ? "Verify your email address using this link. It expires in " + verificationHours + " hours.\n\n" + link
                : "Reset your password using this link. It expires in " + resetMinutes + " minutes. If you did not request this, ignore this email.\n\n" + link;
        emailSender.send(user.getEmail(), subject, body);
    }

    private void sendSafely(AppUser user, AccountTokenPurpose purpose) {
        try {
            issueAndSend(user, purpose);
        } catch (RuntimeException exception) {
            LOGGER.warn("Account email delivery failed for purpose {}", purpose);
        }
    }

    private AccountActionToken findUsable(String rawToken, AccountTokenPurpose purpose) {
        if (rawToken == null || rawToken.isBlank()) throw invalidToken();
        return tokens.findForUpdate(hashToken(rawToken), purpose).filter(token -> token.isUsableAt(Instant.now())).orElseThrow(this::invalidToken);
    }

    private ApiException invalidToken() { return new ApiException(HttpStatus.BAD_REQUEST, "This link is invalid or has expired."); }
    private String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}