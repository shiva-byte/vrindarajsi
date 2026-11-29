package in.vrindarajsi.store.modules.authentication;

import in.vrindarajsi.store.common.ApiException;
import io.jsonwebtoken.Claims;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountSecurityService accountSecurity;
    private final long refreshTokenDays;

    public AuthService(
            AppUserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AccountSecurityService accountSecurity,
            @Value("${app.security.refresh-token-days:30}") long refreshTokenDays) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.accountSecurity = accountSecurity;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public AuthDtos.TokenResponse register(AuthDtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        AppUser user = users.save(new AppUser(email, request.displayName().trim(), passwordEncoder.encode(request.password()), UserRole.CUSTOMER));
        accountSecurity.sendVerificationIfConfigured(user);
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .filter(AppUser::isActive)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        return issueTokens(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.TokenResponse refresh(String rawToken) {
        RefreshToken oldToken = refreshTokens.findByTokenHash(hashToken(rawToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired."));
        Instant now = Instant.now();
        if (!oldToken.isActiveAt(now)) {
            if (oldToken.getRevokedAt() != null) {
                refreshTokens.revokeAllForUser(oldToken.getUser().getId(), now);
            }
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired.");
        }
        AppUser user = oldToken.getUser();
        if (!user.isActive()) {
            oldToken.revoke(now, null);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive.");
        }
        AuthDtos.TokenResponse response = issueTokens(user);
        RefreshToken replacement = refreshTokens.findByTokenHash(hashToken(response.refreshToken())).orElseThrow();
        oldToken.revoke(now, replacement.getId());
        return response;
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(hashToken(rawToken))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> token.revoke(Instant.now(), null));
    }

    public AuthDtos.UserView currentUser(String email) {
        AppUser user = users.findByEmailIgnoreCase(email)
                .filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        return userView(user);
    }

    public Claims parseAccessToken(String token) {
        try {
            return jwtService.parse(token);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private AuthDtos.TokenResponse issueTokens(AppUser user) {
        JwtService.IssuedAccessToken accessToken = jwtService.issue(user);
        byte[] randomBytes = new byte[48];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        refreshTokens.save(new RefreshToken(user, hashToken(rawRefreshToken), Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS)));
        return new AuthDtos.TokenResponse(accessToken.value(), rawRefreshToken, "Bearer", accessToken.expiresAt(), userView(user));
    }

    private AuthDtos.UserView userView(AppUser user) {
        return new AuthDtos.UserView(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), user.isEmailVerified());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}