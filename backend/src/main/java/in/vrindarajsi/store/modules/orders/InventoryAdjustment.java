package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "inventory_adjustments")
public class InventoryAdjustment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private AppUser actor;

    @Column(name = "quantity_delta", nullable = false)
    private int quantityDelta;

    @Column(nullable = false, length = 300)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected InventoryAdjustment() { }

    public InventoryAdjustment(ProductVariant variant, AppUser actor, int quantityDelta, String reason) {
        this.variant = variant;
        this.actor = actor;
        this.quantityDelta = quantityDelta;
        this.reason = reason;
    }

    public UUID getId() { return id; }
    public int getQuantityDelta() { return quantityDelta; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}