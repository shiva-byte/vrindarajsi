package in.vrindarajsi.store.modules.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "collections")
public class StoreCollection {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String slug;

    private String description;

    @Column(name = "cover_image_url")
    private String coverImageUrl;

    @Column(name = "meta_title", length = 180)
    private String metaTitle;

    @Column(name = "meta_description", length = 320)
    private String metaDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CollectionStatus status = CollectionStatus.DRAFT;

    @Column(name = "featured_on_homepage", nullable = false)
    private boolean featuredOnHomepage;

    @Column(name = "publish_at")
    private Instant publishAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StoreCollection() { }

    public StoreCollection(String name, String slug, String description, CollectionStatus status, boolean featuredOnHomepage) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.status = status;
        this.featuredOnHomepage = featuredOnHomepage;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public CollectionStatus getStatus() { return status; }
    public boolean isFeaturedOnHomepage() { return featuredOnHomepage; }

    public void update(String name, String slug, String description, CollectionStatus status, boolean featuredOnHomepage) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.status = status;
        this.featuredOnHomepage = featuredOnHomepage;
    }
}