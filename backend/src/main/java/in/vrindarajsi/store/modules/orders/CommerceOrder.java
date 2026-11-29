package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.authentication.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "orders")
public class CommerceOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_number", nullable = false, unique = true, length = 32)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private AppUser customer;

    @Column(name = "guest_email", length = 320)
    private String guestEmail;

    @Column(name = "guest_phone", length = 32)
    private String guestPhone;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 32)
    private OrderStatus orderStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 32)
    private PaymentStatus paymentStatus;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "subtotal_minor", nullable = false)
    private long subtotalMinor;

    @Column(name = "discount_minor", nullable = false)
    private long discountMinor;

    @Column(name = "tax_minor", nullable = false)
    private long taxMinor;

    @Column(name = "shipping_minor", nullable = false)
    private long shippingMinor;

    @Column(name = "total_minor", nullable = false)
    private long totalMinor;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shipping_address", nullable = false, columnDefinition = "jsonb")
    private String shippingAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected CommerceOrder() { }

    public CommerceOrder(String orderNumber, AppUser customer, String guestEmail, String guestPhone, String idempotencyKey,
            String currency, long subtotalMinor, long discountMinor, long taxMinor, long shippingMinor, long totalMinor, String shippingAddress) {
        this.orderNumber = orderNumber;
        this.customer = customer;
        this.guestEmail = guestEmail;
        this.guestPhone = guestPhone;
        this.idempotencyKey = idempotencyKey;
        this.orderStatus = OrderStatus.PENDING_PAYMENT;
        this.paymentStatus = PaymentStatus.PENDING;
        this.currency = currency;
        this.subtotalMinor = subtotalMinor;
        this.discountMinor = discountMinor;
        this.taxMinor = taxMinor;
        this.shippingMinor = shippingMinor;
        this.totalMinor = totalMinor;
        this.shippingAddress = shippingAddress;
    }

    public UUID getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public AppUser getCustomer() { return customer; }
    public String getGuestEmail() { return guestEmail; }
    public String getGuestPhone() { return guestPhone; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public OrderStatus getOrderStatus() { return orderStatus; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public String getCurrency() { return currency; }
    public long getSubtotalMinor() { return subtotalMinor; }
    public long getDiscountMinor() { return discountMinor; }
    public long getTaxMinor() { return taxMinor; }
    public long getShippingMinor() { return shippingMinor; }
    public long getTotalMinor() { return totalMinor; }
    public String getShippingAddress() { return shippingAddress; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateFulfillmentStatus(OrderStatus next) { this.orderStatus = next; this.updatedAt = Instant.now(); }
    public void markPaymentPaid() { this.paymentStatus = PaymentStatus.PAID; if (orderStatus == OrderStatus.PENDING_PAYMENT) orderStatus = OrderStatus.CONFIRMED; this.updatedAt = Instant.now(); }
    public void markPaymentFailed() { this.paymentStatus = PaymentStatus.FAILED; this.updatedAt = Instant.now(); }
    public void updatePaymentStatus(PaymentStatus status) { this.paymentStatus = status; this.updatedAt = Instant.now(); }
}