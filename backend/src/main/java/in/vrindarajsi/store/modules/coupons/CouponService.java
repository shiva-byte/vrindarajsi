package in.vrindarajsi.store.modules.coupons;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.cart.CartDtos.CartView;
import in.vrindarajsi.store.modules.cart.CartService;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CouponService {
    private final CouponRepository coupons;
    private final CartService carts;
    private final AuditEventService audit;

    public CouponService(CouponRepository coupons, CartService carts, AuditEventService audit) { this.coupons = coupons; this.carts = carts; this.audit = audit; }

    @Transactional(readOnly = true)
    public List<CouponDtos.CouponView> list() { return coupons.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList(); }

    @Transactional
    public CouponDtos.CouponView create(CouponDtos.CouponRequest request, String actorEmail, String ipAddress) {
        validateRequest(request);
        Coupon coupon = new Coupon(normalize(request.code()), request.couponType(), request.valueMinor(), request.minimumCartMinor(), request.maximumDiscountMinor(), request.usageLimit(), request.startsAt(), request.expiresAt(), request.active());
        CouponDtos.CouponView created = view(coupons.save(coupon));
        audit.record(actorEmail, "COUPON_CREATED", "Coupon", created.id().toString(), ipAddress, null, created);
        return created;
    }

    @Transactional
    public CouponDtos.CouponView update(UUID id, CouponDtos.CouponRequest request, String actorEmail, String ipAddress) {
        validateRequest(request);
        Coupon coupon = coupons.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Coupon was not found."));
        CouponDtos.CouponView previous = view(coupon);
        coupon.update(normalize(request.code()), request.couponType(), request.valueMinor(), request.minimumCartMinor(), request.maximumDiscountMinor(), request.usageLimit(), request.startsAt(), request.expiresAt(), request.active());
        CouponDtos.CouponView updated = view(coupon);
        audit.record(actorEmail, "COUPON_UPDATED", "Coupon", id.toString(), ipAddress, previous, updated);
        return updated;
    }

    @Transactional
    public CouponDtos.CouponView setActive(UUID id, boolean active, String actorEmail, String ipAddress) {
        Coupon coupon = coupons.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Coupon was not found."));
        CouponDtos.CouponView previous = view(coupon);
        coupon.setActive(active);
        CouponDtos.CouponView updated = view(coupon);
        audit.record(actorEmail, active ? "COUPON_ACTIVATED" : "COUPON_DEACTIVATED", "Coupon", id.toString(), ipAddress, previous, updated);
        return updated;
    }

    @Transactional(readOnly = true)
    public CouponDtos.CouponQuote validate(String email, UUID cartId, String code) {
        CartView cart = carts.getCart(cartId, email);
        return validateSubtotal(cart.subtotalMinor(), cart.currency(), code);
    }

    @Transactional(readOnly = true)
    public CouponDtos.CouponQuote validateSubtotal(long subtotalMinor, String currency, String code) {
        Coupon coupon = coupons.findByCodeIgnoreCase(normalize(code)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Coupon code is not valid."));
        if (!coupon.isUsableAt(Instant.now())) throw new ApiException(HttpStatus.CONFLICT, "Coupon is inactive, expired, or has reached its usage limit.");
        if (subtotalMinor < coupon.getMinimumCartMinor()) throw new ApiException(HttpStatus.CONFLICT, "Cart does not meet the coupon minimum.");
        long discount = switch (coupon.getCouponType()) {
            case FREE_SHIPPING -> 0;
            case FLAT -> Math.min(coupon.getValueMinor(), subtotalMinor);
            case PERCENTAGE -> calculatePercent(subtotalMinor, coupon.getValueMinor());
        };
        if (coupon.getMaximumDiscountMinor() != null) discount = Math.min(discount, coupon.getMaximumDiscountMinor());
        boolean freeShipping = coupon.getCouponType() == CouponType.FREE_SHIPPING;
        return new CouponDtos.CouponQuote(coupon.getCode(), discount, freeShipping, currency, "Coupon validated against the server cart.");
    }

    @Transactional
    public Coupon redeem(String code) {
        Coupon coupon = coupons.findByCodeForUpdate(normalize(code)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Coupon code is not valid."));
        if (!coupon.isUsableAt(Instant.now())) throw new ApiException(HttpStatus.CONFLICT, "Coupon is inactive, expired, or has reached its usage limit.");
        coupon.recordRedemption();
        return coupon;
    }

    private long calculatePercent(long amountMinor, long basisPoints) {
        if (basisPoints < 1 || basisPoints > 10000) throw new ApiException(HttpStatus.CONFLICT, "Coupon percentage is invalid.");
        return BigDecimal.valueOf(amountMinor).multiply(BigDecimal.valueOf(basisPoints)).divide(BigDecimal.valueOf(10000), 0, RoundingMode.HALF_UP).longValueExact();
    }

    private void validateRequest(CouponDtos.CouponRequest request) {
        if (request.couponType() == CouponType.PERCENTAGE && (request.valueMinor() < 1 || request.valueMinor() > 10000)) throw new ApiException(HttpStatus.BAD_REQUEST, "Percentage coupon value must be in basis points from 1 through 10000.");
        if (request.expiresAt() != null && request.startsAt() != null && request.expiresAt().isBefore(request.startsAt())) throw new ApiException(HttpStatus.BAD_REQUEST, "Coupon expiry must be after its start time.");
    }

    private CouponDtos.CouponView view(Coupon coupon) { return new CouponDtos.CouponView(coupon.getId(), coupon.getCode(), coupon.getCouponType(), coupon.getValueMinor(), coupon.getMinimumCartMinor(), coupon.getMaximumDiscountMinor(), coupon.getUsageLimit(), coupon.getUsedCount(), coupon.getStartsAt(), coupon.getExpiresAt(), coupon.isActive()); }
    private String normalize(String code) { return code.trim().toUpperCase(Locale.ROOT); }
}