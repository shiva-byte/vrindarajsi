package in.vrindarajsi.store.modules.orders;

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
import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItemSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CommerceOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @Column(name = "product_name_snapshot", nullable = false, length = 200)
    private String productNameSnapshot;

    @Column(name = "sku_snapshot", nullable = false, length = 80)
    private String skuSnapshot;

    @Column(name = "variant_snapshot", length = 200)
    private String variantSnapshot;

    @Column(name = "unit_price_minor", nullable = false)
    private long unitPriceMinor;

    @Column(name = "discount_minor", nullable = false)
    private long discountMinor;

    @Column(name = "tax_minor", nullable = false)
    private long taxMinor;

    @Column(nullable = false)
    private int quantity;

    protected OrderItemSnapshot() { }

    public OrderItemSnapshot(CommerceOrder order, ProductVariant variant, String productNameSnapshot, String skuSnapshot,
            String variantSnapshot, long unitPriceMinor, long discountMinor, long taxMinor, int quantity) {
        this.order = order;
        this.variant = variant;
        this.productNameSnapshot = productNameSnapshot;
        this.skuSnapshot = skuSnapshot;
        this.variantSnapshot = variantSnapshot;
        this.unitPriceMinor = unitPriceMinor;
        this.discountMinor = discountMinor;
        this.taxMinor = taxMinor;
        this.quantity = quantity;
    }

    public UUID getId() { return id; }
    public CommerceOrder getOrder() { return order; }
    public ProductVariant getVariant() { return variant; }
    public String getProductNameSnapshot() { return productNameSnapshot; }
    public String getSkuSnapshot() { return skuSnapshot; }
    public String getVariantSnapshot() { return variantSnapshot; }
    public long getUnitPriceMinor() { return unitPriceMinor; }
    public long getDiscountMinor() { return discountMinor; }
    public long getTaxMinor() { return taxMinor; }
    public int getQuantity() { return quantity; }
}