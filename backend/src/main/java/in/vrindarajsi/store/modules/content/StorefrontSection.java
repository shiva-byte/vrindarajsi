package in.vrindarajsi.store.modules.content;

import in.vrindarajsi.store.modules.authentication.AppUser;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "storefront_sections")
public class StorefrontSection {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "section_key", nullable = false, unique = true, length = 80)
    private String sectionKey;

    @Column(nullable = false, length = 180)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String content = "{}";

    @Column(nullable = false)
    private boolean visible;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private AppUser updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected StorefrontSection() { }

    public StorefrontSection(String sectionKey, String title, String content, boolean visible, int sortOrder, AppUser updatedBy) {
        this.sectionKey = sectionKey;
        this.title = title;
        this.content = content;
        this.visible = visible;
        this.sortOrder = sortOrder;
        this.updatedBy = updatedBy;
    }

    public UUID getId() { return id; }
    public String getSectionKey() { return sectionKey; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public boolean isVisible() { return visible; }
    public int getSortOrder() { return sortOrder; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String title, String content, boolean visible, int sortOrder, AppUser updatedBy) {
        this.title = title; this.content = content; this.visible = visible; this.sortOrder = sortOrder; this.updatedBy = updatedBy; this.updatedAt = Instant.now();
    }
}