package in.vrindarajsi.store.modules.customer;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wishlist_items")
@IdClass(WishlistItem.Key.class)
public class WishlistItem {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private AppUser customer;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected WishlistItem() { }

    public WishlistItem(AppUser customer, ProductVariant variant) { this.customer = customer; this.variant = variant; }
    public AppUser getCustomer() { return customer; }
    public ProductVariant getVariant() { return variant; }
    public Instant getCreatedAt() { return createdAt; }

    public static class Key implements Serializable {
        private UUID customer;
        private UUID variant;
        public Key() { }
        public UUID getCustomer() { return customer; }
        public void setCustomer(UUID customer) { this.customer = customer; }
        public UUID getVariant() { return variant; }
        public void setVariant(UUID variant) { this.variant = variant; }
        @Override public boolean equals(Object other) { return other instanceof Key key && java.util.Objects.equals(customer, key.customer) && java.util.Objects.equals(variant, key.variant); }
        @Override public int hashCode() { return java.util.Objects.hash(customer, variant); }
    }
}