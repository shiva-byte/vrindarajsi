package in.vrindarajsi.store.modules.reports;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.authentication.UserRole;
import in.vrindarajsi.store.modules.catalog.ProductRepository;
import in.vrindarajsi.store.modules.catalog.ProductVariantRepository;
import in.vrindarajsi.store.modules.catalog.StoreCollectionRepository;
import in.vrindarajsi.store.modules.coupons.CouponRepository;
import in.vrindarajsi.store.modules.orders.OrderRepository;
import in.vrindarajsi.store.modules.orders.ReturnRequestRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OperationalReportExportServiceTest {
    @Mock private AppUserRepository users;
    @Mock private OrderRepository orders;
    @Mock private ProductVariantRepository variants;
    @Mock private ReturnRequestRepository returns;
    @Mock private CouponRepository coupons;
    @Mock private StoreCollectionRepository collections;
    @Mock private ProductRepository products;
    private OperationalReportExportService exports;

    @BeforeEach
    void setUp() {
        exports = new OperationalReportExportService(users, orders, variants, returns, coupons, collections, products);
    }

    @Test
    void catalogManagerCannotExportCustomerReport() {
        when(users.findByEmailIgnoreCase("catalog@example.test"))
                .thenReturn(Optional.of(new AppUser("catalog@example.test", "Catalog", "hash", UserRole.CATALOG_MANAGER)));

        assertThrows(ApiException.class, () -> exports.export("catalog@example.test", "customers"));

        verify(users, never()).findAllByRoleOrderByCreatedAtDesc(UserRole.CUSTOMER);
    }

    @Test
    void customerCsvEscapesSpreadsheetFormulas() {
        when(users.findByEmailIgnoreCase("admin@example.test"))
                .thenReturn(Optional.of(new AppUser("admin@example.test", "Admin", "hash", UserRole.STORE_ADMIN)));
        when(users.findAllByRoleOrderByCreatedAtDesc(UserRole.CUSTOMER))
                .thenReturn(List.of(new AppUser("customer@example.test", "=2+3", "hash", UserRole.CUSTOMER)));
        when(orders.countByCustomerId(org.mockito.ArgumentMatchers.any())).thenReturn(2L);

        String csv = exports.export("admin@example.test", "customers");

        assertTrue(csv.contains("'=2+3"));
        assertTrue(csv.contains("customer@example.test"));
    }
}