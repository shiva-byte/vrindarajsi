package in.vrindarajsi.store.modules.catalog;

import in.vrindarajsi.store.modules.catalog.CatalogDtos.CategoryRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CategoryView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CollectionRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CollectionView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.PageView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.ProductRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.ProductView;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

@RestController
public class CatalogController {
    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/v1/categories")
    public List<CategoryView> categories() { return catalog.publicCategories(); }

    @GetMapping("/api/v1/collections")
    public List<CollectionView> collections(@RequestParam(defaultValue = "false") boolean featured) { return catalog.publicCollections(featured); }

    @GetMapping("/api/v1/products")
    public PageView<ProductView> products(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String collection,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String fabric,
            @RequestParam(required = false) Boolean availability,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int pageSize,
            @RequestParam(defaultValue = "newest") String sort) {
        return catalog.publicProducts(query, category, collection, size, color, fabric, availability, page, pageSize, sort);
    }

    @GetMapping("/api/v1/products/{slug}")
    public ProductView product(@PathVariable String slug) { return catalog.publicProduct(slug); }

    @GetMapping("/api/v1/admin/categories")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public List<CategoryView> adminCategories() { return catalog.adminCategories(); }

    @PostMapping("/api/v1/admin/categories")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryView createCategory(@AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CategoryRequest request) { return catalog.createCategory(request, actorEmail, servletRequest.getRemoteAddr()); }

    @PutMapping("/api/v1/admin/categories/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public CategoryView updateCategory(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CategoryRequest request) { return catalog.updateCategory(id, request, actorEmail, servletRequest.getRemoteAddr()); }

    @DeleteMapping("/api/v1/admin/categories/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveCategory(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest) { catalog.archiveCategory(id, actorEmail, servletRequest.getRemoteAddr()); }

    @GetMapping("/api/v1/admin/collections")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public List<CollectionView> adminCollections() { return catalog.adminCollections(); }

    @PostMapping("/api/v1/admin/collections")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionView createCollection(@AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CollectionRequest request) { return catalog.createCollection(request, actorEmail, servletRequest.getRemoteAddr()); }

    @PutMapping("/api/v1/admin/collections/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public CollectionView updateCollection(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CollectionRequest request) { return catalog.updateCollection(id, request, actorEmail, servletRequest.getRemoteAddr()); }

    @GetMapping("/api/v1/admin/products")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public PageView<ProductView> adminProducts(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int pageSize, @RequestParam(required = false) String query) {
        return catalog.adminProducts(page, pageSize, query);
    }

    @PostMapping("/api/v1/admin/products")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public ResponseEntity<ProductView> createProduct(@AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody ProductRequest request) {
        ProductView product = catalog.createProduct(request, actorEmail, servletRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }

    @PutMapping("/api/v1/admin/products/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public ProductView updateProduct(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody ProductRequest request) { return catalog.updateProduct(id, request, actorEmail, servletRequest.getRemoteAddr()); }

    @PutMapping("/api/v1/admin/products/{id}/variant-availability")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public ProductView updateVariantAvailability(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail,
            HttpServletRequest servletRequest, @Valid @RequestBody CatalogDtos.VariantAvailabilityRequest request) {
        return catalog.updateVariantAvailability(id, request, actorEmail, servletRequest.getRemoteAddr());
    }

    @DeleteMapping("/api/v1/admin/products/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveProduct(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest) { catalog.archiveProduct(id, actorEmail, servletRequest.getRemoteAddr()); }
}