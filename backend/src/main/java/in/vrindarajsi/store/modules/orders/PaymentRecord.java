package in.vrindarajsi.store.modules.orders;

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

@Entity
@Table(name = "payments")
public class PaymentRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CommerceOrder order;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_reference", length = 160)
    private String providerReference;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(name = "amount_refunded_minor", nullable = false)
    private long amountRefundedMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected PaymentRecord() { }

    public PaymentRecord(CommerceOrder order, String provider, String providerReference, long amountMinor, String currency) {
        this.order = order;
        this.provider = provider;
        this.providerReference = providerReference;
        this.amountMinor = amountMinor;
        this.currency = currency;
    }

    public UUID getId() { return id; }
    public CommerceOrder getOrder() { return order; }
    public String getProvider() { return provider; }
    public String getProviderReference() { return providerReference; }
    public long getAmountMinor() { return amountMinor; }
    public long getAmountRefundedMinor() { return amountRefundedMinor; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public void updateProviderStatus(PaymentStatus status, String providerReference) { this.status = status; if (providerReference != null) this.providerReference = providerReference; this.updatedAt = Instant.now(); }
    public void applyRefund(long refundAmountMinor) {
        if (refundAmountMinor < 1 || refundAmountMinor > amountMinor - amountRefundedMinor) throw new IllegalArgumentException("Refund amount exceeds the remaining captured amount.");
        amountRefundedMinor += refundAmountMinor;
        status = amountRefundedMinor == amountMinor ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
        updatedAt = Instant.now();
    }
}