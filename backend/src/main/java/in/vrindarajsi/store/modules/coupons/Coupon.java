package in.vrindarajsi.store.modules.coupons;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "coupons")
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "coupon_type", nullable = false, length = 24)
    private CouponType couponType;

    @Column(name = "value_minor", nullable = false)
    private long valueMinor;

    @Column(name = "minimum_cart_minor", nullable = false)
    private long minimumCartMinor;

    @Column(name = "maximum_discount_minor")
    private Long maximumDiscountMinor;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    private int usedCount;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Coupon() { }

    public Coupon(String code, CouponType couponType, long valueMinor, long minimumCartMinor, Long maximumDiscountMinor, Integer usageLimit, Instant startsAt, Instant expiresAt, boolean active) {
        this.code = code;
        this.couponType = couponType;
        this.valueMinor = valueMinor;
        this.minimumCartMinor = minimumCartMinor;
        this.maximumDiscountMinor = maximumDiscountMinor;
        this.usageLimit = usageLimit;
        this.startsAt = startsAt;
        this.expiresAt = expiresAt;
        this.active = active;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public CouponType getCouponType() { return couponType; }
    public long getValueMinor() { return valueMinor; }
    public long getMinimumCartMinor() { return minimumCartMinor; }
    public Long getMaximumDiscountMinor() { return maximumDiscountMinor; }
    public Integer getUsageLimit() { return usageLimit; }
    public int getUsedCount() { return usedCount; }
    public void update(String code, CouponType couponType, long valueMinor, long minimumCartMinor, Long maximumDiscountMinor, Integer usageLimit, Instant startsAt, Instant expiresAt, boolean active) {
        this.code = code;
        this.couponType = couponType;
        this.valueMinor = valueMinor;
        this.minimumCartMinor = minimumCartMinor;
        this.maximumDiscountMinor = maximumDiscountMinor;
        this.usageLimit = usageLimit;
        this.startsAt = startsAt;
        this.expiresAt = expiresAt;
        this.active = active;
    }
    public Instant getStartsAt() { return startsAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isUsableAt(Instant now) { return active && (startsAt == null || !startsAt.isAfter(now)) && (expiresAt == null || expiresAt.isAfter(now)) && (usageLimit == null || usedCount < usageLimit); }
    public void recordRedemption() { usedCount++; }
}