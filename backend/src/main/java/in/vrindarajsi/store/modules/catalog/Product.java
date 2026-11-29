package in.vrindarajsi.store.modules.catalog;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(name = "short_description", length = 500)
    private String shortDescription;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "fabric_composition", length = 300)
    private String fabricComposition;

    @Column(name = "set_contents", length = 500)
    private String setContents;

    @Column(name = "fit_guide", columnDefinition = "text")
    private String fitGuide;

    @Column(name = "care_instructions", columnDefinition = "text")
    private String careInstructions;

    @Column(name = "pattern_details", length = 300)
    private String patternDetails;

    @Column(name = "meta_title", length = 180)
    private String metaTitle;

    @Column(name = "meta_description", length = 320)
    private String metaDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ProductStatus status = ProductStatus.DRAFT;

    @Column(nullable = false)
    private boolean featured;

    @ManyToMany
    @JoinTable(name = "collection_products",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "collection_id"))
    private List<StoreCollection> collections = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductVariant> variants = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductMedia> media = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Product() { }

    public Product(Category category, String name, String slug, String shortDescription, String description, ProductStatus status, boolean featured) {
        this.category = category;
        this.name = name;
        this.slug = slug;
        this.shortDescription = shortDescription;
        this.description = description;
        this.status = status;
        this.featured = featured;
    }

    public UUID getId() { return id; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getShortDescription() { return shortDescription; }
    public String getDescription() { return description; }
    public String getFabricComposition() { return fabricComposition; }
    public String getSetContents() { return setContents; }
    public String getFitGuide() { return fitGuide; }
    public String getCareInstructions() { return careInstructions; }
    public String getPatternDetails() { return patternDetails; }
    public ProductStatus getStatus() { return status; }
    public boolean isFeatured() { return featured; }
    public List<StoreCollection> getCollections() { return collections; }
    public List<ProductVariant> getVariants() { return variants; }
    public List<ProductMedia> getMedia() { return media; }

    public void update(Category category, String name, String slug, String shortDescription, String description, ProductStatus status, boolean featured) {
        this.category = category;
        this.name = name;
        this.slug = slug;
        this.shortDescription = shortDescription;
        this.description = description;
        this.status = status;
        this.featured = featured;
        this.updatedAt = Instant.now();
    }

    public void setProductDetails(String fabricComposition, String setContents, String fitGuide, String careInstructions, String patternDetails) {
        this.fabricComposition = fabricComposition;
        this.setContents = setContents;
        this.fitGuide = fitGuide;
        this.careInstructions = careInstructions;
        this.patternDetails = patternDetails;
    }

    public void replaceVariants(List<ProductVariant> nextVariants) {
        variants.clear();
        nextVariants.forEach(variant -> { variant.setProduct(this); variants.add(variant); });
    }

    public void reconcileVariants(Collection<ProductVariant> nextVariants) {
        java.util.Map<String, ProductVariant> existingBySku = variants.stream()
                .collect(java.util.stream.Collectors.toMap(ProductVariant::getSku, variant -> variant));
        java.util.Set<String> retainedSkus = new java.util.HashSet<>();
        for (ProductVariant incoming : nextVariants) {
            ProductVariant existing = existingBySku.get(incoming.getSku());
            if (existing == null) {
                incoming.setProduct(this);
                variants.add(incoming);
            } else {
                existing.updateCatalog(incoming.getSize(), incoming.getColor(), incoming.getFabric(), incoming.getMrpMinor(), incoming.getSellingPriceMinor(), incoming.getCurrency(), incoming.getLowStockThreshold());
                existing.setActive(true);
            }
            retainedSkus.add(incoming.getSku());
        }
        variants.stream().filter(variant -> !retainedSkus.contains(variant.getSku())).forEach(variant -> variant.setActive(false));
    }

    public void replaceMedia(List<ProductMedia> nextMedia) {
        media.clear();
        nextMedia.forEach(asset -> { asset.setProduct(this); media.add(asset); });
    }

    public void setCollections(List<StoreCollection> nextCollections) {
        collections.clear();
        collections.addAll(nextCollections);
    }
}