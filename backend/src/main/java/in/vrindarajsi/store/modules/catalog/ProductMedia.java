package in.vrindarajsi.store.modules.catalog;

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
import java.util.UUID;

@Entity
@Table(name = "product_media")
public class ProductMedia {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @Column(name = "media_url", nullable = false)
    private String mediaUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 16)
    private MediaType mediaType;

    @Column(name = "alt_text", length = 300)
    private String altText;

    @Column(name = "rights_confirmed", nullable = false)
    private boolean rightsConfirmed;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected ProductMedia() { }

    public ProductMedia(String mediaUrl, MediaType mediaType, String altText, int sortOrder, boolean rightsConfirmed) {
        this.mediaUrl = mediaUrl;
        this.mediaType = mediaType;
        this.altText = altText;
        this.sortOrder = sortOrder;
        this.rightsConfirmed = rightsConfirmed;
    }

    public UUID getId() { return id; }
    public String getMediaUrl() { return mediaUrl; }
    public MediaType getMediaType() { return mediaType; }
    public String getAltText() { return altText; }
    public int getSortOrder() { return sortOrder; }
    public boolean isRightsConfirmed() { return rightsConfirmed; }
    public void setProduct(Product product) { this.product = product; }
}