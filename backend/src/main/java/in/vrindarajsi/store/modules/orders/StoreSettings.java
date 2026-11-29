package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.authentication.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "store_settings")
public class StoreSettings {
    @Id
    private Short id = 1;

    @Column(length = 3)
    private String currency;

    @Column(name = "tax_rate_basis_points")
    private Integer taxRateBasisPoints;

    @Column(name = "prices_include_tax")
    private Boolean pricesIncludeTax;

    @Column(name = "flat_shipping_minor")
    private Long flatShippingMinor;

    @Column(name = "return_window_days")
    private Integer returnWindowDays;

    @Column(name = "checkout_enabled", nullable = false)
    private boolean checkoutEnabled;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private AppUser updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected StoreSettings() { }

    public static StoreSettings empty() { return new StoreSettings(); }

    public Short getId() { return id; }
    public String getCurrency() { return currency; }
    public Integer getTaxRateBasisPoints() { return taxRateBasisPoints; }
    public Boolean getPricesIncludeTax() { return pricesIncludeTax; }
    public Long getFlatShippingMinor() { return flatShippingMinor; }
    public Integer getReturnWindowDays() { return returnWindowDays; }
    public boolean isCheckoutEnabled() { return checkoutEnabled; }
    public void update(String currency, Integer taxRateBasisPoints, Boolean pricesIncludeTax, Long flatShippingMinor, Integer returnWindowDays, boolean checkoutEnabled, AppUser actor) {
        this.currency = currency;
        this.taxRateBasisPoints = taxRateBasisPoints;
        this.pricesIncludeTax = pricesIncludeTax;
        this.flatShippingMinor = flatShippingMinor;
        this.returnWindowDays = returnWindowDays;
        this.checkoutEnabled = checkoutEnabled;
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }
}