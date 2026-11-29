package in.vrindarajsi.store.modules.reports;

import java.time.Instant;

public final class ReportDtos {
    private ReportDtos() { }
    public record Dashboard(String timezone, Instant generatedAt, Instant dayStartsAt, long paidSalesTodayMinor, long paidSalesThisMonthMinor,
            long ordersToday, long pendingPaymentOrders, long processingOrders, long deliveredOrders, long returnRequests, long failedPayments,
            long newCustomersThisMonth, long lowStockVariants, long outOfStockVariants, String currency, String note) { }
}