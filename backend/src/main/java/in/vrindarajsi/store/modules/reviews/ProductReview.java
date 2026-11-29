package in.vrindarajsi.store.modules.reviews;

import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.catalog.Product;
import in.vrindarajsi.store.modules.orders.OrderItemSnapshot;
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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews", uniqueConstraints = @UniqueConstraint(columnNames = {"customer_id", "order_item_id"}))
public class ProductReview {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private AppUser customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItemSnapshot orderItem;

    @Column(nullable = false)
    private short rating;

    @Column(nullable = false, length = 2000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReviewStatus status = ReviewStatus.PENDING;

    @Column(name = "verified_purchase", nullable = false)
    private boolean verifiedPurchase;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected ProductReview() { }

    public ProductReview(AppUser customer, Product product, OrderItemSnapshot orderItem, short rating, String body) {
        this.customer = customer;
        this.product = product;
        this.orderItem = orderItem;
        this.rating = rating;
        this.body = body;
        this.verifiedPurchase = true;
    }

    public UUID getId() { return id; }
    public AppUser getCustomer() { return customer; }
    public Product getProduct() { return product; }
    public OrderItemSnapshot getOrderItem() { return orderItem; }
    public short getRating() { return rating; }
    public String getBody() { return body; }
    public ReviewStatus getStatus() { return status; }
    public boolean isVerifiedPurchase() { return verifiedPurchase; }
    public Instant getCreatedAt() { return createdAt; }
    public void moderate(ReviewStatus status) { this.status = status; }
}