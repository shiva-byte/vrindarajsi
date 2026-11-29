package in.vrindarajsi.store.modules.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;

@Entity
@Table(name = "product_variants")
public class ProductVariant {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    @Column(length = 32)
    private String size;

    @Column(length = 80)
    private String color;

    @Column(length = 120)
    private String fabric;

    @Column(name = "mrp_minor", nullable = false)
    private long mrpMinor;

    @Column(name = "selling_price_minor", nullable = false)
    private long sellingPriceMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "reserved_quantity", nullable = false)
    private int reservedQuantity;

    @Column(name = "low_stock_threshold", nullable = false)
    private int lowStockThreshold;

    @Column(name = "sold_quantity", nullable = false)
    private int soldQuantity;

    @Column(name = "returned_quantity", nullable = false)
    private int returnedQuantity;

    @Column(name = "damaged_quantity", nullable = false)
    private int damagedQuantity;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(nullable = false)
    private boolean active = true;

    protected ProductVariant() { }

    public ProductVariant(String sku, String size, String color, String fabric, long mrpMinor, long sellingPriceMinor, String currency, int stockQuantity, int lowStockThreshold) {
        this.sku = sku;
        this.size = size;
        this.color = color;
        this.fabric = fabric;
        this.mrpMinor = mrpMinor;
        this.sellingPriceMinor = sellingPriceMinor;
        this.currency = currency;
        this.stockQuantity = stockQuantity;
        this.lowStockThreshold = lowStockThreshold;
    }

    public UUID getId() { return id; }
    public Product getProduct() { return product; }
    public String getSku() { return sku; }
    public String getSize() { return size; }
    public String getColor() { return color; }
    public String getFabric() { return fabric; }
    public long getMrpMinor() { return mrpMinor; }
    public long getSellingPriceMinor() { return sellingPriceMinor; }
    public String getCurrency() { return currency; }
    public int getStockQuantity() { return stockQuantity; }
    public int getReservedQuantity() { return reservedQuantity; }
    public int getLowStockThreshold() { return lowStockThreshold; }
    public int getSoldQuantity() { return soldQuantity; }
    public int getReturnedQuantity() { return returnedQuantity; }
    public int getDamagedQuantity() { return damagedQuantity; }
    public boolean isActive() { return active; }
    public int getAvailableQuantity() { return stockQuantity - reservedQuantity; }
    public void setProduct(Product product) { this.product = product; }
    public void setActive(boolean active) { this.active = active; }
    public void updateCatalog(String size, String color, String fabric, long mrpMinor, long sellingPriceMinor, String currency, int lowStockThreshold) {
        this.size = size;
        this.color = color;
        this.fabric = fabric;
        this.mrpMinor = mrpMinor;
        this.sellingPriceMinor = sellingPriceMinor;
        this.currency = currency;
        this.lowStockThreshold = lowStockThreshold;
    }
    public void updateSizeAvailability(String size, boolean active) { this.size = size; this.active = active; }
    public void adjustStock(int delta) { if (stockQuantity + delta < reservedQuantity) throw new IllegalArgumentException("Stock cannot be lower than reserved quantity."); stockQuantity += delta; }
    public void reserve(int quantity) { if (!active || quantity <= 0 || getAvailableQuantity() < quantity) throw new IllegalArgumentException("Requested quantity is unavailable."); reservedQuantity += quantity; }
    public void release(int quantity) { if (quantity <= 0 || reservedQuantity < quantity) throw new IllegalArgumentException("Reservation does not exist."); reservedQuantity -= quantity; }
    public void completeSale(int quantity) {
        if (quantity <= 0 || reservedQuantity < quantity || stockQuantity < quantity) throw new IllegalArgumentException("Reservation does not exist.");
        reservedQuantity -= quantity;
        stockQuantity -= quantity;
        soldQuantity += quantity;
    }
}