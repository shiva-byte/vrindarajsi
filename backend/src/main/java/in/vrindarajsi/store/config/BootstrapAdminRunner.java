package in.vrindarajsi.store.config;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.authentication.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class BootstrapAdminRunner {
    @Bean
    ApplicationRunner bootstrapAdmin(
            AppUserRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin-email:}") String email,
            @Value("${app.bootstrap.admin-password:}") String password) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            if (email.isBlank() || password.isBlank() || password.length() < 12) {
                throw new IllegalStateException("Set both bootstrap admin values and use a password of at least 12 characters.");
            }
            if (!users.existsByEmailIgnoreCase(email)) {
                users.save(new AppUser(email.trim().toLowerCase(java.util.Locale.ROOT), "Store Administrator", passwordEncoder.encode(password), UserRole.STORE_ADMIN));
            }
        };
    }
}