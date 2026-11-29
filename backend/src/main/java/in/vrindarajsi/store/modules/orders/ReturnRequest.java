package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.authentication.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToMany;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "return_requests")
public class ReturnRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CommerceOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private AppUser customer;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false, length = 24)
    private String status = "REQUESTED";

    @Column(name = "resolution_note", length = 500)
    private String resolutionNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "returnRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReturnRequestItem> items = new ArrayList<>();

    protected ReturnRequest() { }

    public ReturnRequest(CommerceOrder order, AppUser customer, String reason) { this.order = order; this.customer = customer; this.reason = reason; }
    public UUID getId() { return id; }
    public CommerceOrder getOrder() { return order; }
    public AppUser getCustomer() { return customer; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ReturnRequestItem> getItems() { return items; }
    public void addItem(ReturnRequestItem item) { item.setReturnRequest(this); items.add(item); }
    public void updateStatus(String status, String note) { this.status = status; this.resolutionNote = note; this.updatedAt = Instant.now(); }
}