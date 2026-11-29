package in.vrindarajsi.store.modules.reports;

import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.authentication.UserRole;
import in.vrindarajsi.store.modules.catalog.ProductVariantRepository;
import in.vrindarajsi.store.modules.orders.OrderRepository;
import in.vrindarajsi.store.modules.orders.OrderStatus;
import in.vrindarajsi.store.modules.orders.PaymentStatus;
import in.vrindarajsi.store.modules.orders.ReturnRequestRepository;
import in.vrindarajsi.store.modules.orders.StoreSettingsRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {
    private final OrderRepository orders;
    private final ProductVariantRepository variants;
    private final AppUserRepository users;
    private final ReturnRequestRepository returns;
    private final StoreSettingsRepository settings;

    public ReportService(OrderRepository orders, ProductVariantRepository variants, AppUserRepository users, ReturnRequestRepository returns, StoreSettingsRepository settings) {
        this.orders = orders;
        this.variants = variants;
        this.users = users;
        this.returns = returns;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public ReportDtos.Dashboard dashboard() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant dayStart = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant monthStart = YearMonth.from(today).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant now = Instant.now();
        String currency = settings.getSettings().map(setting -> setting.getCurrency()).orElse(null);
        return new ReportDtos.Dashboard("UTC", now, dayStart,
                orders.sumPaidRevenueSince(PaymentStatus.PAID, dayStart), orders.sumPaidRevenueSince(PaymentStatus.PAID, monthStart),
                orders.countByCreatedAtAfter(dayStart), orders.countByPaymentStatusAndCreatedAtAfter(PaymentStatus.PENDING, dayStart),
                orders.countByOrderStatus(OrderStatus.PROCESSING), orders.countByOrderStatus(OrderStatus.DELIVERED),
                returns.countByStatus("REQUESTED"), orders.countByPaymentStatusAndCreatedAtAfter(PaymentStatus.FAILED, dayStart),
                users.countByRoleAndCreatedAtAfter(UserRole.CUSTOMER, monthStart), variants.countLowStockVariants(), variants.countOutOfStockVariants(), currency,
                "Metrics are database aggregates as of generatedAt; visitor analytics are not included.");
    }
}