package in.vrindarajsi.store.modules.cart;

import in.vrindarajsi.store.modules.authentication.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "carts")
public class Cart {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private AppUser customer;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Cart() { }

    public Cart(AppUser customer, Instant expiresAt) {
        this.customer = customer;
        this.expiresAt = expiresAt;
    }

    public UUID getId() { return id; }
    public AppUser getCustomer() { return customer; }
    public Instant getExpiresAt() { return expiresAt; }
    public List<CartItem> getItems() { return items; }
    public void touch() { updatedAt = Instant.now(); }
    public void addItem(CartItem item) { item.setCart(this); items.add(item); touch(); }
    public void removeItem(CartItem item) { items.remove(item); item.setCart(null); touch(); }
    public void clearItems() { items.clear(); touch(); }
}