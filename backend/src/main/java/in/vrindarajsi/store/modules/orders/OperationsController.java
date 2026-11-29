package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutSettingsRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutSettingsView;
import in.vrindarajsi.store.modules.orders.OrderDtos.FulfillmentStatusRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.OrderView;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnRequestCreate;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnStatusRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnView;
import in.vrindarajsi.store.modules.orders.OrderDtos.StockAdjustmentView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.StockAdjustmentRequest;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OperationsController {
    private final OrderService orders;
    private final InventoryService inventory;
    private final StoreSettingsService settings;

    public OperationsController(OrderService orders, InventoryService inventory, StoreSettingsService settings) {
        this.orders = orders;
        this.inventory = inventory;
        this.settings = settings;
    }

    @GetMapping("/api/v1/customer/orders")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<OrderView> customerOrders(@AuthenticationPrincipal String email) { return orders.customerOrders(email); }

    @GetMapping("/api/v1/customer/returns")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<ReturnView> customerReturns(@AuthenticationPrincipal String email) { return orders.customerReturns(email); }

    @PostMapping("/api/v1/customer/returns")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnView requestReturn(@AuthenticationPrincipal String email, @Valid @RequestBody ReturnRequestCreate request) { return orders.createReturn(email, request); }

    @GetMapping("/api/v1/admin/orders")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public Page<OrderView> adminOrders(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int pageSize, @RequestParam(required = false) OrderStatus status) {
        return orders.adminOrders(page, pageSize, status);
    }

    @PatchMapping("/api/v1/admin/orders/{orderId}/fulfillment")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public OrderView updateFulfillment(@PathVariable UUID orderId, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody FulfillmentStatusRequest request) {
        return orders.updateFulfillment(orderId, actorEmail, servletRequest.getRemoteAddr(), request.orderStatus(), request.note());
    }

    @GetMapping("/api/v1/admin/returns")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public List<ReturnView> adminReturns() { return orders.adminReturns(); }

    @PatchMapping("/api/v1/admin/returns/{returnId}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ReturnView updateReturn(@PathVariable UUID returnId, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody ReturnStatusRequest request) {
        return orders.updateReturnStatus(returnId, actorEmail, servletRequest.getRemoteAddr(), request.status(), request.note());
    }

    @PatchMapping("/api/v1/admin/inventory/variants/{variantId}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public StockAdjustmentView adjustStock(@PathVariable UUID variantId, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody StockAdjustmentRequest request) {
        ProductVariant variant = inventory.adjust(variantId, actorEmail, request.quantityDelta(), request.reason(), servletRequest.getRemoteAddr());
        return new StockAdjustmentView(variant.getId(), variant.getSku(), variant.getStockQuantity(), variant.getReservedQuantity(), variant.getAvailableQuantity());
    }

    @GetMapping("/api/v1/admin/settings/checkout")
    @PreAuthorize("hasRole('STORE_ADMIN')")
    public CheckoutSettingsView checkoutSettings() { return settings.get(); }

    @PutMapping("/api/v1/admin/settings/checkout")
    @PreAuthorize("hasRole('STORE_ADMIN')")
    public CheckoutSettingsView updateCheckoutSettings(@AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CheckoutSettingsRequest request) {
        return settings.update(actorEmail, servletRequest.getRemoteAddr(), request);
    }
}