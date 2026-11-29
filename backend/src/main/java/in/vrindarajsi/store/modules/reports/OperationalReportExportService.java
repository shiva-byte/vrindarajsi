package in.vrindarajsi.store.modules.reports;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationalReportExportService {
    private static final int MAX_ORDER_EXPORT = 10000;
    private final AppUserRepository users;
    private final OrderRepository orders;
    private final ProductVariantRepository variants;
    private final ReturnRequestRepository returns;
    private final CouponRepository coupons;
    private final StoreCollectionRepository collections;
    private final ProductRepository products;

    public OperationalReportExportService(AppUserRepository users, OrderRepository orders, ProductVariantRepository variants,
            ReturnRequestRepository returns, CouponRepository coupons, StoreCollectionRepository collections, ProductRepository products) {
        this.users = users;
        this.orders = orders;
        this.variants = variants;
        this.returns = returns;
        this.coupons = coupons;
        this.collections = collections;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public String export(String actorEmail, String reportType) {
        AppUser actor = users.findByEmailIgnoreCase(actorEmail).filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        String type = reportType.toUpperCase(Locale.ROOT);
        authorize(actor.getRole(), type);
        return switch (type) {
            case "SALES", "ORDERS" -> orderReport();
            case "INVENTORY" -> inventoryReport();
            case "RETURNS" -> returnReport();
            case "COUPONS" -> couponReport();
            case "CUSTOMERS" -> customerReport();
            case "COLLECTIONS" -> collectionReport();
            case "PRODUCTS" -> productReport();
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported report type.");
        };
    }

    private void authorize(UserRole role, String type) {
        boolean orderReport = List.of("SALES", "ORDERS", "RETURNS", "CUSTOMERS").contains(type);
        boolean catalogReport = List.of("INVENTORY", "COUPONS", "COLLECTIONS", "PRODUCTS").contains(type);
        if (role != UserRole.STORE_ADMIN && !(orderReport && role == UserRole.ORDER_MANAGER) && !(catalogReport && role == UserRole.CATALOG_MANAGER)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This role cannot export that report.");
        }
    }

    private String orderReport() {
        var page = orders.findAllByOrderByCreatedAtDesc(PageRequest.of(0, MAX_ORDER_EXPORT));
        if (page.getTotalElements() > MAX_ORDER_EXPORT) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Order report exceeds the export limit; narrow the report period first.");
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("Order", "Customer email", "Created", "Currency", "Subtotal minor", "Discount minor", "Tax minor", "Shipping minor", "Total minor", "Payment", "Order status"));
        page.getContent().forEach(order -> rows.add(List.of(order.getOrderNumber(), nullToEmpty(order.getCustomer() == null ? order.getGuestEmail() : order.getCustomer().getEmail()), order.getCreatedAt(), order.getCurrency(), order.getSubtotalMinor(), order.getDiscountMinor(), order.getTaxMinor(), order.getShippingMinor(), order.getTotalMinor(), order.getPaymentStatus(), order.getOrderStatus())));
        return csv(rows);
    }

    private String inventoryReport() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("SKU", "Product", "Size", "Color", "Stock", "Reserved", "Available", "Sold", "Returned", "Damaged", "Low-stock threshold"));
        variants.findAll().forEach(variant -> rows.add(List.of(variant.getSku(), variant.getProduct().getName(), nullToEmpty(variant.getSize()), nullToEmpty(variant.getColor()), variant.getStockQuantity(), variant.getReservedQuantity(), variant.getAvailableQuantity(), variant.getSoldQuantity(), variant.getReturnedQuantity(), variant.getDamagedQuantity(), variant.getLowStockThreshold())));
        return csv(rows);
    }

    private String returnReport() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("Order", "Status", "Reason", "Created", "Customer email"));
        returns.findAllByOrderByCreatedAtDesc().forEach(request -> rows.add(List.of(request.getOrder().getOrderNumber(), request.getStatus(), request.getReason(), request.getCreatedAt(), request.getCustomer() == null ? "" : request.getCustomer().getEmail())));
        return csv(rows);
    }

    private String couponReport() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("Code", "Type", "Value minor", "Minimum cart minor", "Maximum discount minor", "Used", "Usage limit", "Starts", "Expires", "Active"));
        coupons.findAllByOrderByCreatedAtDesc().forEach(coupon -> rows.add(List.of(coupon.getCode(), coupon.getCouponType(), coupon.getValueMinor(), coupon.getMinimumCartMinor(), coupon.getMaximumDiscountMinor() == null ? "" : coupon.getMaximumDiscountMinor(), coupon.getUsedCount(), coupon.getUsageLimit() == null ? "" : coupon.getUsageLimit(), coupon.getStartsAt() == null ? "" : coupon.getStartsAt(), coupon.getExpiresAt() == null ? "" : coupon.getExpiresAt(), coupon.isActive())));
        return csv(rows);
    }

    private String customerReport() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("Name", "Email", "Joined", "Active", "Order count"));
        users.findAllByRoleOrderByCreatedAtDesc(UserRole.CUSTOMER).forEach(user -> rows.add(List.of(user.getDisplayName(), user.getEmail(), user.getCreatedAt(), user.isActive(), orders.countByCustomerId(user.getId()))));
        return csv(rows);
    }

    private String collectionReport() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("Name", "Slug", "Status", "Featured on homepage", "Description"));
        collections.findAll().forEach(collection -> rows.add(List.of(collection.getName(), collection.getSlug(), collection.getStatus(), collection.isFeaturedOnHomepage(), nullToEmpty(collection.getDescription()))));
        return csv(rows);
    }

    private String productReport() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("Product", "Slug", "Category", "Status", "Featured", "SKU", "Size", "Color", "Currency", "MRP minor", "Selling price minor", "Available"));
        products.findAll().forEach(product -> product.getVariants().stream().filter(variant -> variant.isActive()).forEach(variant -> rows.add(List.of(product.getName(), product.getSlug(), product.getCategory().getName(), product.getStatus(), product.isFeatured(), variant.getSku(), nullToEmpty(variant.getSize()), nullToEmpty(variant.getColor()), variant.getCurrency(), variant.getMrpMinor(), variant.getSellingPriceMinor(), variant.getAvailableQuantity()))));
        return csv(rows);
    }

    private String csv(List<List<?>> rows) {
        return rows.stream().map(row -> row.stream().map(value -> quote(value == null ? "" : String.valueOf(value))).collect(java.util.stream.Collectors.joining(",")))
                .collect(java.util.stream.Collectors.joining("\r\n", "\uFEFF", "\r\n"));
    }

    private String quote(String value) {
        String safe = value.matches("^[\\s]*[=+@-].*") ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private String nullToEmpty(String value) { return value == null ? "" : value; }
}
