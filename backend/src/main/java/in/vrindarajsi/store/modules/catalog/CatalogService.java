package in.vrindarajsi.store.modules.catalog;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CategoryRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CategoryView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CollectionRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.CollectionView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.MediaRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.MediaView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.PageView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.ProductRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.ProductView;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.VariantRequest;
import in.vrindarajsi.store.modules.catalog.CatalogDtos.VariantView;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    private final CategoryRepository categories;
    private final StoreCollectionRepository collections;
    private final ProductRepository products;
    private final AuditEventService audit;

    public CatalogService(CategoryRepository categories, StoreCollectionRepository collections, ProductRepository products, AuditEventService audit) {
        this.categories = categories;
        this.collections = collections;
        this.products = products;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> publicCategories() {
        return categories.findAllByVisibleTrueAndArchivedFalseOrderBySortOrderAscNameAsc().stream().map(this::categoryView).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryView> adminCategories() {
        return categories.findAllByOrderBySortOrderAscNameAsc().stream().map(this::categoryView).toList();
    }

    @Transactional
    public CategoryView createCategory(CategoryRequest request, String actorEmail, String ipAddress) {
        CategoryView created = categoryView(categories.save(new Category(request.name().trim(), request.slug(), request.description(), request.visible(), request.sortOrder())));
        audit.record(actorEmail, "CATEGORY_CREATED", "Category", created.id().toString(), ipAddress, null, created);
        return created;
    }

    @Transactional
    public CategoryView updateCategory(UUID id, CategoryRequest request, String actorEmail, String ipAddress) {
        Category category = categories.findById(id).orElseThrow(() -> notFound("Category"));
        CategoryView previous = categoryView(category);
        category.update(request.name().trim(), request.slug(), request.description(), request.visible(), request.sortOrder());
        CategoryView updated = categoryView(category);
        audit.record(actorEmail, "CATEGORY_UPDATED", "Category", id.toString(), ipAddress, previous, updated);
        return updated;
    }

    @Transactional
    public void archiveCategory(UUID id, String actorEmail, String ipAddress) {
        Category category = categories.findById(id).orElseThrow(() -> notFound("Category"));
        CategoryView previous = categoryView(category);
        category.archive();
        audit.record(actorEmail, "CATEGORY_ARCHIVED", "Category", id.toString(), ipAddress, previous, categoryView(category));
    }

    @Transactional(readOnly = true)
    public List<CollectionView> publicCollections(boolean featuredOnly) {
        List<StoreCollection> result = featuredOnly
                ? collections.findAllByFeaturedOnHomepageTrueAndStatusOrderByNameAsc(CollectionStatus.PUBLISHED)
                : collections.findAllByStatusOrderByNameAsc(CollectionStatus.PUBLISHED);
        return result.stream().map(this::collectionView).toList();
    }

    @Transactional(readOnly = true)
    public List<CollectionView> adminCollections() {
        return collections.findAll().stream().sorted(java.util.Comparator.comparing(StoreCollection::getName)).map(this::collectionView).toList();
    }

    @Transactional
    public CollectionView createCollection(CollectionRequest request, String actorEmail, String ipAddress) {
        validateCollectionPublish(request);
        CollectionView created = collectionView(collections.save(new StoreCollection(request.name().trim(), request.slug(), request.description(), request.status(), request.featuredOnHomepage())));
        audit.record(actorEmail, "COLLECTION_CREATED", "Collection", created.id().toString(), ipAddress, null, created);
        return created;
    }

    @Transactional
    public CollectionView updateCollection(UUID id, CollectionRequest request, String actorEmail, String ipAddress) {
        validateCollectionPublish(request);
        StoreCollection collection = collections.findById(id).orElseThrow(() -> notFound("Collection"));
        CollectionView previous = collectionView(collection);
        collection.update(request.name().trim(), request.slug(), request.description(), request.status(), request.featuredOnHomepage());
        CollectionView updated = collectionView(collection);
        audit.record(actorEmail, "COLLECTION_UPDATED", "Collection", id.toString(), ipAddress, previous, updated);
        return updated;
    }

    @Transactional(readOnly = true)
    public PageView<ProductView> publicProducts(
            String query, String category, String collection, String size, String color, String fabric,
            Boolean availability, int page, int pageSize, String sort) {
        validatePagination(page, pageSize);
        Sort ordering = switch (sort == null ? "newest" : sort) {
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            case "name" -> Sort.by(Sort.Direction.ASC, "name");
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Supported catalog sort values are newest and name.");
        };
        Specification<Product> specification = ProductSpecifications.search(ProductStatus.PUBLISHED, query, category, collection, size, color, fabric, availability);
        Page<Product> result = products.findAll(specification, PageRequest.of(page, pageSize, ordering));
        return new PageView<>(result.getContent().stream().map(this::productView).toList(), page, pageSize, result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ProductView publicProduct(String slug) {
        Product product = products.findPublishedBySlug(slug, ProductStatus.PUBLISHED).orElseThrow(() -> notFound("Product"));
        return productView(product);
    }

    @Transactional(readOnly = true)
    public PageView<ProductView> adminProducts(int page, int pageSize, String query) {
        validatePagination(page, pageSize);
        Specification<Product> specification = ProductSpecifications.search(null, query, null, null, null, null, null, null);
        Page<Product> result = products.findAll(specification, PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageView<>(result.getContent().stream().map(this::adminProductView).toList(), page, pageSize, result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public ProductView updateVariantAvailability(UUID productId, CatalogDtos.VariantAvailabilityRequest request, String actorEmail, String ipAddress) {
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product"));
        ProductView previous = adminProductView(product);
        java.util.Map<String, CatalogDtos.VariantAvailability> requested = request.variants().stream().collect(java.util.stream.Collectors.toMap(CatalogDtos.VariantAvailability::sku, variant -> variant, (first, duplicate) -> {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A SKU may only be specified once.");
        }));
        java.util.Map<String, ProductVariant> existing = product.getVariants().stream().collect(java.util.stream.Collectors.toMap(ProductVariant::getSku, variant -> variant));
        if (requested.size() != existing.size() || !existing.keySet().containsAll(requested.keySet())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Submit every existing SKU when changing available sizes.");
        }
        requested.forEach((sku, update) -> existing.get(sku).updateSizeAvailability(update.size(), update.active()));
        ProductView updated = adminProductView(product);
        audit.record(actorEmail, "PRODUCT_VARIANT_AVAILABILITY_UPDATED", "Product", productId.toString(), ipAddress, previous, updated);
        return updated;
    }

    @Transactional
    public ProductView createProduct(ProductRequest request, String actorEmail, String ipAddress) {
        validateProduct(request);
        Category category = categories.findById(request.categoryId()).orElseThrow(() -> notFound("Category"));
        List<StoreCollection> productCollections = loadCollections(request.collectionIds());
        Product product = new Product(category, request.name().trim(), request.slug(), request.shortDescription(), request.description(), request.status(), request.featured());
        product.setProductDetails(request.fabricComposition(), request.setContents(), request.fitGuide(), request.careInstructions(), request.patternDetails());
        product.reconcileVariants(request.variants().stream().map(this::variant).toList());
        product.replaceMedia(request.media().stream().map(this::media).toList());
        product.setCollections(productCollections);
        ProductView created = productView(products.save(product));
        audit.record(actorEmail, "PRODUCT_CREATED", "Product", created.id().toString(), ipAddress, null, created);
        return created;
    }

    @Transactional
    public ProductView updateProduct(UUID id, ProductRequest request, String actorEmail, String ipAddress) {
        validateProduct(request);
        Product product = products.findById(id).orElseThrow(() -> notFound("Product"));
        ProductView previous = productView(product);
        Category category = categories.findById(request.categoryId()).orElseThrow(() -> notFound("Category"));
        List<StoreCollection> productCollections = loadCollections(request.collectionIds());
        for (VariantRequest incoming : request.variants()) {
            product.getVariants().stream().filter(existing -> existing.getSku().equals(incoming.sku())).findFirst().ifPresent(existing -> {
                if (existing.getStockQuantity() != incoming.stockQuantity()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Inventory must be changed through the stock adjustment endpoint.");
                }
            });
        }
        product.update(category, request.name().trim(), request.slug(), request.shortDescription(), request.description(), request.status(), request.featured());
        product.setProductDetails(request.fabricComposition(), request.setContents(), request.fitGuide(), request.careInstructions(), request.patternDetails());
        product.reconcileVariants(request.variants().stream().map(this::variant).toList());
        product.replaceMedia(request.media().stream().map(this::media).toList());
        product.setCollections(productCollections);
        ProductView updated = productView(product);
        audit.record(actorEmail, "PRODUCT_UPDATED", "Product", id.toString(), ipAddress, previous, updated);
        return updated;
    }

    @Transactional
    public void archiveProduct(UUID id, String actorEmail, String ipAddress) {
        Product product = products.findById(id).orElseThrow(() -> notFound("Product"));
        ProductView previous = productView(product);
        product.update(product.getCategory(), product.getName(), product.getSlug(), product.getShortDescription(), product.getDescription(), ProductStatus.ARCHIVED, false);
        audit.record(actorEmail, "PRODUCT_ARCHIVED", "Product", id.toString(), ipAddress, previous, productView(product));
    }

    private void validateProduct(ProductRequest request) {
        if (request.variants().isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "A product requires at least one variant.");
        if (request.variants().stream().anyMatch(variant -> variant.sellingPriceMinor() > variant.mrpMinor())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selling price cannot exceed MRP.");
        }
        if (request.variants().stream().map(VariantRequest::currency).distinct().count() > 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "All variants of a product must use the same currency.");
        }
        if (request.status() == ProductStatus.PUBLISHED) {
            if (request.media().isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Published products require approved media.");
            if (request.media().stream().anyMatch(media -> !media.rightsConfirmed())) throw new ApiException(HttpStatus.BAD_REQUEST, "Media rights must be confirmed before publishing.");
            if (request.media().stream().anyMatch(media -> media.mediaType() == MediaType.IMAGE && (media.altText() == null || media.altText().isBlank()))) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Product images require descriptive alt text before publishing.");
            }
        }
    }

    private void validateCollectionPublish(CollectionRequest request) {
        if (request.status() == CollectionStatus.PUBLISHED && request.featuredOnHomepage() && (request.description() == null || request.description().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Homepage collections require an approved description.");
        }
    }

    private List<StoreCollection> loadCollections(List<UUID> ids) {
        List<StoreCollection> found = collections.findAllById(ids);
        if (found.size() != ids.stream().distinct().count()) throw new ApiException(HttpStatus.BAD_REQUEST, "One or more collections do not exist.");
        return found;
    }

    private ProductVariant variant(VariantRequest request) {
        return new ProductVariant(request.sku().trim(), request.size(), request.color(), request.fabric(), request.mrpMinor(), request.sellingPriceMinor(), request.currency(), request.stockQuantity(), request.lowStockThreshold());
    }

    private ProductMedia media(MediaRequest request) {
        return new ProductMedia(request.mediaUrl().trim(), request.mediaType(), request.altText(), request.sortOrder(), request.rightsConfirmed());
    }

    private ProductView productView(Product product) {
        return productView(product, false);
    }

    private ProductView adminProductView(Product product) {
        return productView(product, true);
    }

    private ProductView productView(Product product, boolean includeInactiveVariants) {
        return new ProductView(product.getId(), product.getName(), product.getSlug(), product.getShortDescription(), product.getDescription(),
                product.getFabricComposition(), product.getSetContents(), product.getFitGuide(), product.getCareInstructions(), product.getPatternDetails(),
                product.getStatus(), product.isFeatured(), categoryView(product.getCategory()), product.getCollections().stream().map(this::collectionView).toList(),
                product.getVariants().stream().filter(variant -> includeInactiveVariants || variant.isActive()).map(variant -> new VariantView(variant.getId(), variant.getSku(), variant.getSize(), variant.getColor(), variant.getFabric(), variant.getMrpMinor(), variant.getSellingPriceMinor(), variant.getCurrency(), variant.getAvailableQuantity(), variant.getLowStockThreshold(), variant.isActive())).toList(),
                product.getMedia().stream().map(media -> new MediaView(media.getId(), media.getMediaUrl(), media.getMediaType(), media.getAltText(), media.getSortOrder())).toList());
    }

    private CategoryView categoryView(Category category) {
        return new CategoryView(category.getId(), category.getName(), category.getSlug(), category.getDescription(), category.isVisible(), category.getSortOrder());
    }

    private CollectionView collectionView(StoreCollection collection) {
        return new CollectionView(collection.getId(), collection.getName(), collection.getSlug(), collection.getDescription(), collection.getStatus(), collection.isFeaturedOnHomepage());
    }

    private void validatePagination(int page, int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be non-negative and pageSize must be between 1 and 100.");
    }

    private ApiException notFound(String resource) {
        return new ApiException(HttpStatus.NOT_FOUND, resource + " was not found.");
    }
}