package in.vrindarajsi.store.modules.authentication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class StaffAdminServiceTest {
    @Mock private AppUserRepository users;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditEventService audit;
    @Mock private RefreshTokenRepository refreshTokens;

    private StaffAdminService service;

    @BeforeEach
    void setUp() {
        service = new StaffAdminService(users, passwordEncoder, audit, refreshTokens);
    }

    @Test
    void createsStaffWithHashedPasswordAfterLockingActiveAdmins() {
        when(passwordEncoder.encode("temporary-password-123")).thenReturn("encoded-password-hash");
        when(users.existsByEmailIgnoreCase("catalog@example.test")).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        StaffAdminDtos.StaffView created = service.create("admin@example.test", "127.0.0.1",
                new StaffAdminDtos.CreateStaffRequest("Catalog@Example.Test", "temporary-password-123", "Catalog Operator", UserRole.CATALOG_MANAGER));

        assertEquals("catalog@example.test", created.email());
        assertEquals(UserRole.CATALOG_MANAGER, created.role());
        InOrder callOrder = inOrder(users, passwordEncoder);
        callOrder.verify(users).lockActiveByRole(UserRole.STORE_ADMIN);
        callOrder.verify(passwordEncoder).encode("temporary-password-123");
        verify(users).save(any(AppUser.class));
        verify(audit).record(eq("admin@example.test"), eq("STAFF_USER_CREATED"), eq("AppUser"), eq(created.id().toString()), eq("127.0.0.1"), isNull(), any());
    }

    @Test
    void refusesToDemoteTheLastActiveStoreAdmin() {
        UUID id = UUID.randomUUID();
        AppUser admin = new AppUser("admin@example.test", "Administrator", "hash", UserRole.STORE_ADMIN);
        when(users.findById(id)).thenReturn(Optional.of(admin));
        when(users.countByRoleAndActiveTrue(UserRole.STORE_ADMIN)).thenReturn(1L);

        assertThrows(ApiException.class, () -> service.changeRole("owner@example.test", "127.0.0.1", id, UserRole.ORDER_MANAGER));

        assertEquals(UserRole.STORE_ADMIN, admin.getRole());
        verify(users).lockActiveByRole(UserRole.STORE_ADMIN);
        verify(audit, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void refusesToDeactivateTheLastActiveStoreAdmin() {
        UUID id = UUID.randomUUID();
        AppUser admin = new AppUser("admin@example.test", "Administrator", "hash", UserRole.STORE_ADMIN);
        when(users.findById(id)).thenReturn(Optional.of(admin));
        when(users.countByRoleAndActiveTrue(UserRole.STORE_ADMIN)).thenReturn(1L);

        assertThrows(ApiException.class, () -> service.deactivate("owner@example.test", "127.0.0.1", id));

        assertEquals(true, admin.isActive());
        verify(users).lockActiveByRole(UserRole.STORE_ADMIN);
        verify(audit, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void revokesRefreshSessionsAfterRoleChanges() {
        UUID id = UUID.randomUUID();
        AppUser admin = new AppUser("admin@example.test", "Administrator", "hash", UserRole.STORE_ADMIN);
        ReflectionTestUtils.setField(admin, "id", id);
        when(users.findById(id)).thenReturn(Optional.of(admin));
        when(users.countByRoleAndActiveTrue(UserRole.STORE_ADMIN)).thenReturn(2L);

        StaffAdminDtos.StaffView updated = service.changeRole("owner@example.test", "127.0.0.1", id, UserRole.ORDER_MANAGER);

        assertEquals(UserRole.ORDER_MANAGER, updated.role());
        verify(refreshTokens).revokeAllForUser(org.mockito.ArgumentMatchers.eq(id), any(java.time.Instant.class));
    }
}