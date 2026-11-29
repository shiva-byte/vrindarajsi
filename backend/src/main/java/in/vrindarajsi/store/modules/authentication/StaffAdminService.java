package in.vrindarajsi.store.modules.authentication;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffAdminService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventService audit;
    private final RefreshTokenRepository refreshTokens;

    public StaffAdminService(AppUserRepository users, PasswordEncoder passwordEncoder, AuditEventService audit, RefreshTokenRepository refreshTokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.refreshTokens = refreshTokens;
    }

    @Transactional(readOnly = true)
    public List<StaffAdminDtos.StaffView> list() {
        return java.util.Arrays.stream(UserRole.values()).filter(role -> role != UserRole.CUSTOMER)
                .flatMap(role -> users.findAllByRoleOrderByCreatedAtDesc(role).stream()).map(this::view).toList();
    }

    @Transactional
    public StaffAdminDtos.StaffView create(String actorEmail, String ipAddress, StaffAdminDtos.CreateStaffRequest request) {
        users.lockActiveByRole(UserRole.STORE_ADMIN);
        requireStaffRole(request.role());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        AppUser user = users.save(new AppUser(email, request.displayName().trim(), passwordEncoder.encode(request.password()), request.role()));
        audit.record(actorEmail, "STAFF_USER_CREATED", "AppUser", user.getId().toString(), ipAddress, null, new RoleChange(email, request.role()));
        return view(user);
    }

    @Transactional
    public StaffAdminDtos.StaffView changeRole(String actorEmail, String ipAddress, UUID id, UserRole role) {
        users.lockActiveByRole(UserRole.STORE_ADMIN);
        requireStaffRole(role);
        AppUser user = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Staff account was not found."));
        UserRole previous = user.getRole();
        if (previous == UserRole.STORE_ADMIN && role != UserRole.STORE_ADMIN && users.countByRoleAndActiveTrue(UserRole.STORE_ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "The last active Store Admin cannot be demoted.");
        }
        user.updateRole(role);
        refreshTokens.revokeAllForUser(user.getId(), java.time.Instant.now());
        audit.record(actorEmail, "STAFF_ROLE_CHANGED", "AppUser", id.toString(), ipAddress, new RoleChange(user.getEmail(), previous), new RoleChange(user.getEmail(), role));
        return view(user);
    }

    @Transactional
    public StaffAdminDtos.StaffView deactivate(String actorEmail, String ipAddress, UUID id) {
        users.lockActiveByRole(UserRole.STORE_ADMIN);
        AppUser user = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Staff account was not found."));
        if (user.getRole() == UserRole.CUSTOMER) throw new ApiException(HttpStatus.BAD_REQUEST, "Use customer controls for customer accounts.");
        if (user.getRole() == UserRole.STORE_ADMIN && user.isActive() && users.countByRoleAndActiveTrue(UserRole.STORE_ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "The last active Store Admin cannot be deactivated.");
        }
        user.deactivate();
        refreshTokens.revokeAllForUser(user.getId(), java.time.Instant.now());
        audit.record(actorEmail, "STAFF_USER_DEACTIVATED", "AppUser", id.toString(), ipAddress, new RoleChange(user.getEmail(), user.getRole()), new RoleChange(user.getEmail(), "INACTIVE"));
        return view(user);
    }

    private void requireStaffRole(UserRole role) {
        if (role == UserRole.CUSTOMER) throw new ApiException(HttpStatus.BAD_REQUEST, "Customer is not a staff role.");
    }

    private StaffAdminDtos.StaffView view(AppUser user) { return new StaffAdminDtos.StaffView(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), user.isActive(), user.getCreatedAt()); }
    private record RoleChange(String email, Object role) { }
}