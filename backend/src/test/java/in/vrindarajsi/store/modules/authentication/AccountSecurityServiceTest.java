package in.vrindarajsi.store.modules.authentication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AccountSecurityServiceTest {
    @Mock private AppUserRepository users;
    @Mock private AccountActionTokenRepository tokens;
    @Mock private RefreshTokenRepository refreshTokens;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TransactionalEmailSender emailSender;

    private AccountSecurityService service;

    @BeforeEach
    void setUp() {
        service = new AccountSecurityService(users, tokens, refreshTokens, passwordEncoder, emailSender, "http://localhost:3000", 24, 30);
    }

    @Test
    void resetRequestIsNonEnumeratingWhenEmailDeliveryIsDisabled() {
        when(emailSender.isReady()).thenReturn(false);

        var response = service.requestPasswordReset("unknown@example.test");

        assertEquals(true, response.success());
        verify(users, never()).findByEmailIgnoreCase(org.mockito.ArgumentMatchers.anyString());
        verify(emailSender, never()).send(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void resetRequestRemainsGenericWhenEmailDeliveryFails() {
        AppUser user = new AppUser("shopper@example.test", "Shopper", "hash", UserRole.CUSTOMER);
        when(emailSender.isReady()).thenReturn(true);
        when(users.findByEmailIgnoreCase("shopper@example.test")).thenReturn(Optional.of(user));
        doThrow(new IllegalStateException("mail transport failure")).when(emailSender)
                .send(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());

        var response = service.requestPasswordReset("shopper@example.test");

        assertEquals("If email delivery is enabled and an active account matches, a password reset link will be sent.", response.message());
    }

    @Test
    void passwordResetConsumesTokenAndRevokesRefreshSessions() throws Exception {
        String rawToken = "one-time-reset-token";
        AppUser user = new AppUser("shopper@example.test", "Shopper", "old-hash", UserRole.CUSTOMER);
        UUID userId = UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", userId);
        AccountActionToken token = new AccountActionToken(user, hash(rawToken), AccountTokenPurpose.PASSWORD_RESET, Instant.now().plusSeconds(600));
        when(tokens.findForUpdate(hash(rawToken), AccountTokenPurpose.PASSWORD_RESET)).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("new-secure-password-123")).thenReturn("new-password-hash");

        var response = service.resetPassword(rawToken, "new-secure-password-123");

        assertEquals("new-password-hash", user.getPasswordHash());
        assertNotNull(token.getUsedAt());
        assertEquals(true, response.success());
        verify(refreshTokens).revokeAllForUser(eq(userId), any(Instant.class));
    }

    @Test
    void expiredPasswordResetTokenIsRejectedWithoutChangingPassword() throws Exception {
        String rawToken = "expired-reset-token";
        AppUser user = new AppUser("shopper@example.test", "Shopper", "old-hash", UserRole.CUSTOMER);
        AccountActionToken token = new AccountActionToken(user, hash(rawToken), AccountTokenPurpose.PASSWORD_RESET, Instant.now().minusSeconds(1));
        when(tokens.findForUpdate(hash(rawToken), AccountTokenPurpose.PASSWORD_RESET)).thenReturn(Optional.of(token));

        assertThrows(ApiException.class, () -> service.resetPassword(rawToken, "new-secure-password-123"));

        assertEquals("old-hash", user.getPasswordHash());
        verify(passwordEncoder, never()).encode(org.mockito.ArgumentMatchers.anyString());
    }

    private String hash(String token) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }
}