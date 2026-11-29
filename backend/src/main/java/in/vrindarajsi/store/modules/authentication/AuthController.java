package in.vrindarajsi.store.modules.authentication;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final long refreshTokenDays;
    private final boolean secureCookie;

    public AuthController(AuthService authService,
            @Value("${app.security.refresh-token-days:30}") long refreshTokenDays,
            @Value("${app.security.refresh-cookie-secure:false}") boolean secureCookie) {
        this.authService = authService;
        this.refreshTokenDays = refreshTokenDays;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.TokenResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return withRefreshCookie(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.TokenResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return withRefreshCookie(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthDtos.TokenResponse> refresh(@org.springframework.web.bind.annotation.CookieValue(name = "vrindarajsi_refresh", required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) throw new in.vrindarajsi.store.common.ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Refresh token is missing.");
        return withRefreshCookie(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthDtos.MessageResponse> logout(@org.springframework.web.bind.annotation.CookieValue(name = "vrindarajsi_refresh", required = false) String refreshToken) {
        if (refreshToken != null) authService.logout(refreshToken);
        ResponseCookie expired = refreshCookie("", Duration.ZERO);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, expired.toString()).body(new AuthDtos.MessageResponse(true, "You have been signed out."));
    }

    @GetMapping("/me")
    public AuthDtos.UserView me(@AuthenticationPrincipal String email) {
        return authService.currentUser(email);
    }

    private ResponseEntity<AuthDtos.TokenResponse> withRefreshCookie(AuthDtos.TokenResponse response) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken(), Duration.ofDays(refreshTokenDays)).toString()).body(response);
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from("vrindarajsi_refresh", value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }
}