package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.cart.CartDtos.CartView;
import in.vrindarajsi.store.modules.cart.CartService;
import in.vrindarajsi.store.modules.coupons.CouponDtos;
import in.vrindarajsi.store.modules.coupons.CouponService;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutQuoteRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutQuoteView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutQuoteService {
    private final CartService carts;
    private final StoreSettingsRepository settings;
    private final CouponService coupons;

    public CheckoutQuoteService(CartService carts, StoreSettingsRepository settings, CouponService coupons) {
        this.carts = carts;
        this.settings = settings;
        this.coupons = coupons;
    }

    @Transactional(readOnly = true)
    public CheckoutQuoteView quote(CheckoutQuoteRequest request, String customerEmail) {
        CartView cart = carts.getCart(request.cartId(), customerEmail);
        if (cart.items().isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        StoreSettings store = settings.getSettings().orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Checkout settings are not configured."));
        if (!store.isCheckoutEnabled() || store.getCurrency() == null || store.getTaxRateBasisPoints() == null || store.getPricesIncludeTax() == null || store.getFlatShippingMinor() == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Checkout is unavailable until currency, tax treatment, and shipping charges are configured.");
        }
        if (!store.getCurrency().equals(cart.currency())) throw new ApiException(HttpStatus.CONFLICT, "Cart currency does not match the store currency.");
        CouponDtos.CouponQuote coupon = request.couponCode() == null || request.couponCode().isBlank() ? null : coupons.validateSubtotal(cart.subtotalMinor(), cart.currency(), request.couponCode());
        long discount = coupon == null ? 0 : coupon.discountMinor();
        long taxable = Math.max(0, cart.subtotalMinor() - discount);
        long tax = calculateTax(taxable, store.getTaxRateBasisPoints(), store.getPricesIncludeTax());
        long shipping = coupon != null && coupon.freeShipping() ? 0 : store.getFlatShippingMinor();
        long total = Math.addExact(Math.addExact(taxable, store.getPricesIncludeTax() ? 0 : tax), shipping);
        return new CheckoutQuoteView(cart.id(), store.getCurrency(), cart.subtotalMinor(), discount, tax, shipping, total, coupon == null ? null : coupon.code(), store.getPricesIncludeTax(), "Quote only. Stock and external shipping serviceability are checked again when an order is placed.");
    }

    private long calculateTax(long amountMinor, int taxRateBasisPoints, boolean pricesIncludeTax) {
        long divisor = pricesIncludeTax ? 10000L + taxRateBasisPoints : 10000L;
        return BigDecimal.valueOf(amountMinor)
                .multiply(BigDecimal.valueOf(taxRateBasisPoints))
                .divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}