package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.cart.Cart;
import in.vrindarajsi.store.modules.cart.CartItem;
import in.vrindarajsi.store.modules.cart.CartRepository;
import in.vrindarajsi.store.modules.catalog.ProductStatus;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import in.vrindarajsi.store.modules.catalog.ProductVariantRepository;
import in.vrindarajsi.store.modules.coupons.CouponDtos;
import in.vrindarajsi.store.modules.coupons.CouponService;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutAddress;
import in.vrindarajsi.store.modules.orders.OrderDtos.PlaceOrderRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.PlaceOrderView;
import in.vrindarajsi.store.modules.payments.PaymentGateway;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutOrderService {
    private final CartRepository carts;
    private final ProductVariantRepository variants;
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final PaymentRecordRepository payments;
    private final AppUserRepository users;
    private final StoreSettingsRepository settings;
    private final PaymentGateway paymentGateway;
    private final AuditEventService audit;
    private final ObjectMapper objectMapper;
    private final CouponService coupons;

    public CheckoutOrderService(CartRepository carts, ProductVariantRepository variants, OrderRepository orders, OrderItemRepository orderItems,
            PaymentRecordRepository payments, AppUserRepository users, StoreSettingsRepository settings, PaymentGateway paymentGateway,
            AuditEventService audit, ObjectMapper objectMapper, CouponService coupons) {
        this.carts = carts;
        this.variants = variants;
        this.orders = orders;
        this.orderItems = orderItems;
        this.payments = payments;
        this.users = users;
        this.settings = settings;
        this.paymentGateway = paymentGateway;
        this.audit = audit;
        this.objectMapper = objectMapper;
        this.coupons = coupons;
    }

    @Transactional
    public PlaceOrderView placeOrder(String idempotencyKey, String customerEmail, String ipAddress, PlaceOrderRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 120) throw new ApiException(HttpStatus.BAD_REQUEST, "A valid Idempotency-Key header is required.");
        CommerceOrder existing = orders.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) return existingCheckout(existing, customerEmail, request.address());
        if (!paymentGateway.isConfigured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Razorpay is not configured.");

        StoreSettings store = settings.getSettings().orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Checkout settings are not configured."));
        if (!store.isCheckoutEnabled() || store.getCurrency() == null || store.getTaxRateBasisPoints() == null || store.getPricesIncludeTax() == null || store.getFlatShippingMinor() == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Checkout is unavailable until currency, tax treatment, and shipping charges are configured.");
        }

        Cart cart = carts.findByIdForCheckout(request.cartId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart was not found or has expired."));
        String authenticatedEmail = customerEmail == null || customerEmail.equals("anonymousUser") ? null : customerEmail;
        AppUser customer = authenticatedEmail == null ? null : users.findByEmailIgnoreCase(authenticatedEmail)
                .filter(AppUser::isActive).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        if (cart.getCustomer() != null && (customer == null || !cart.getCustomer().getId().equals(customer.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This cart does not belong to the current customer.");
        }
        if (cart.getItems().isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Your cart is empty.");

        long subtotal = 0;
        for (CartItem item : cart.getItems()) {
            ProductVariant variant = variants.findByIdForUpdate(item.getVariant().getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart variant is no longer available."));
            if (!variant.isActive() || variant.getProduct().getStatus() != ProductStatus.PUBLISHED) throw new ApiException(HttpStatus.CONFLICT, "A cart item is no longer available.");
            if (!store.getCurrency().equals(variant.getCurrency())) throw new ApiException(HttpStatus.CONFLICT, "Cart currency does not match store currency.");
            if (variant.getAvailableQuantity() < item.getQuantity()) throw new ApiException(HttpStatus.CONFLICT, "Requested quantity exceeds available inventory.");
            subtotal = Math.addExact(subtotal, Math.multiplyExact(variant.getSellingPriceMinor(), item.getQuantity()));
        }

        CouponDtos.CouponQuote couponQuote = request.couponCode() == null || request.couponCode().isBlank() ? null : coupons.validateSubtotal(subtotal, store.getCurrency(), request.couponCode());
        long discount = couponQuote == null ? 0 : couponQuote.discountMinor();
        long taxable = Math.max(0, subtotal - discount);
        long tax = calculateTax(taxable, store.getTaxRateBasisPoints(), store.getPricesIncludeTax());
        long shipping = couponQuote != null && couponQuote.freeShipping() ? 0 : store.getFlatShippingMinor();
        long total = Math.addExact(Math.addExact(taxable, store.getPricesIncludeTax() ? 0 : tax), shipping);
        String orderNumber = "VR" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd")) + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(java.util.Locale.ROOT);
        CommerceOrder order = new CommerceOrder(orderNumber, customer, customer == null ? request.address().email() : null,
                customer == null ? request.address().phone() : null, idempotencyKey, store.getCurrency(), subtotal, discount, tax, shipping, total, serializeAddress(request.address()));
        orders.saveAndFlush(order);

        long allocatedDiscount = 0;
        long allocatedTax = 0;
        for (int itemIndex = 0; itemIndex < cart.getItems().size(); itemIndex++) {
            CartItem item = cart.getItems().get(itemIndex);
            ProductVariant variant = variants.findByIdForUpdate(item.getVariant().getId()).orElseThrow();
            variant.reserve(item.getQuantity());
            String variantDescription = String.join(" / ", java.util.stream.Stream.of(variant.getSize(), variant.getColor(), variant.getFabric()).filter(value -> value != null && !value.isBlank()).toList());
            long lineGross = Math.multiplyExact(variant.getSellingPriceMinor(), item.getQuantity());
            long lineDiscount = itemIndex == cart.getItems().size() - 1 ? discount - allocatedDiscount : allocateDiscount(discount, lineGross, subtotal);
            allocatedDiscount += lineDiscount;
            long lineTax = calculateTax(Math.max(0, lineGross - lineDiscount), store.getTaxRateBasisPoints(), store.getPricesIncludeTax());
            if (itemIndex == cart.getItems().size() - 1) lineTax = tax - allocatedTax;
            allocatedTax += lineTax;
            orderItems.save(new OrderItemSnapshot(order, variant, variant.getProduct().getName(), variant.getSku(), variantDescription, variant.getSellingPriceMinor(), lineDiscount, lineTax, item.getQuantity()));
        }

        PaymentGateway.PaymentOrder gatewayOrder = paymentGateway.createOrder(orderNumber, total, store.getCurrency(), idempotencyKey);
        payments.save(new PaymentRecord(order, "RAZORPAY", gatewayOrder.providerOrderId(), total, store.getCurrency()));
        if (couponQuote != null) coupons.redeem(couponQuote.code());
        cart.clearItems();
        audit.record(customerEmail, "ORDER_CREATED", "Order", order.getId().toString(), ipAddress, null, new OrderAuditState(orderNumber, OrderStatus.PENDING_PAYMENT, PaymentStatus.PENDING, total));
        return new PlaceOrderView(order.getId(), orderNumber, "RAZORPAY", gatewayOrder.providerOrderId(), paymentGateway.publicKeyId(), store.getCurrency(), total, order.getPaymentStatus());
    }

    private PlaceOrderView existingCheckout(CommerceOrder order, String customerEmail, CheckoutAddress address) {
        boolean ownerMatches = order.getCustomer() != null
                ? customerEmail != null && order.getCustomer().getEmail().equalsIgnoreCase(customerEmail)
                : order.getGuestEmail() != null && order.getGuestEmail().equalsIgnoreCase(address.email()) && order.getGuestPhone().equals(address.phone());
        if (!ownerMatches) throw new ApiException(HttpStatus.NOT_FOUND, "Order was not found.");
        PaymentRecord payment = payments.findFirstByOrderIdOrderByCreatedAtDesc(order.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Existing order has no payment record."));
        return new PlaceOrderView(order.getId(), order.getOrderNumber(), payment.getProvider(), payment.getProviderReference(), paymentGateway.publicKeyId(), order.getCurrency(), order.getTotalMinor(), order.getPaymentStatus());
    }

    private long calculateTax(long amountMinor, int taxRateBasisPoints, boolean pricesIncludeTax) {
        long divisor = pricesIncludeTax ? 10000L + taxRateBasisPoints : 10000L;
        return BigDecimal.valueOf(amountMinor).multiply(BigDecimal.valueOf(taxRateBasisPoints))
                .divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_UP).longValueExact();
    }

    private long allocateDiscount(long discountMinor, long lineGross, long subtotal) {
        if (discountMinor <= 0 || subtotal <= 0) return 0;
        return BigDecimal.valueOf(discountMinor).multiply(BigDecimal.valueOf(lineGross)).divide(BigDecimal.valueOf(subtotal), 0, RoundingMode.DOWN).longValueExact();
    }

    private String serializeAddress(CheckoutAddress address) {
        try { return objectMapper.writeValueAsString(address); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("Shipping address could not be serialized.", exception); }
    }

    public record OrderAuditState(String orderNumber, OrderStatus orderStatus, PaymentStatus paymentStatus, long totalMinor) { }
}