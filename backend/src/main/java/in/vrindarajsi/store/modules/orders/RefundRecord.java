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

@Entity
@Table(name = "refunds")
public class RefundRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CommerceOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private PaymentRecord payment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_request_id", nullable = false)
    private ReturnRequest returnRequest;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_reference", unique = true, length = 160)
    private String providerReference;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
    private String idempotencyKey;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RefundStatus status = RefundStatus.REQUESTED;

    @Column(name = "final_for_return", nullable = false)
    private boolean finalForReturn;

    @Column(length = 500)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by")
    private AppUser requestedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected RefundRecord() { }

    public RefundRecord(CommerceOrder order, PaymentRecord payment, ReturnRequest returnRequest, String provider,
            String idempotencyKey, long amountMinor, String currency, boolean finalForReturn, String note, AppUser requestedBy) {
        this.order = order;
        this.payment = payment;
        this.returnRequest = returnRequest;
        this.provider = provider;
        this.idempotencyKey = idempotencyKey;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.finalForReturn = finalForReturn;
        this.note = note;
        this.requestedBy = requestedBy;
    }

    public UUID getId() { return id; }
    public CommerceOrder getOrder() { return order; }
    public PaymentRecord getPayment() { return payment; }
    public ReturnRequest getReturnRequest() { return returnRequest; }
    public String getProvider() { return provider; }
    public String getProviderReference() { return providerReference; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public RefundStatus getStatus() { return status; }
    public boolean isFinalForReturn() { return finalForReturn; }
    public String getNote() { return note; }
    public AppUser getRequestedBy() { return requestedBy; }
    public Instant getCreatedAt() { return createdAt; }

    public boolean updateFromProvider(String providerReference, RefundStatus nextStatus) {
        if (status == RefundStatus.PROCESSED || status == RefundStatus.FAILED) return false;
        if (providerReference != null) this.providerReference = providerReference;
        boolean newlyProcessed = nextStatus == RefundStatus.PROCESSED;
        this.status = nextStatus;
        this.updatedAt = Instant.now();
        return newlyProcessed;
    }
}