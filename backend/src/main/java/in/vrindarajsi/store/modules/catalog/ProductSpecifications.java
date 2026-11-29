package in.vrindarajsi.store.modules.catalog;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {
    private ProductSpecifications() { }

    public static Specification<Product> search(
            ProductStatus status,
            String query,
            String categorySlug,
            String collectionSlug,
            String size,
            String color,
            String fabric,
            Boolean availableOnly) {
        return (root, criteriaQuery, builder) -> {
            criteriaQuery.distinct(true);
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (status != null) predicates.add(builder.equal(root.get("status"), status));
            if (categorySlug != null && !categorySlug.isBlank()) predicates.add(builder.equal(root.join("category").get("slug"), categorySlug));
            if (collectionSlug != null && !collectionSlug.isBlank()) predicates.add(builder.equal(root.join("collections").get("slug"), collectionSlug));
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                Join<Product, ProductVariant> variants = root.join("variants", JoinType.LEFT);
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("name")), pattern),
                        builder.like(builder.lower(root.get("slug")), pattern),
                        builder.like(builder.lower(variants.get("sku")), pattern)));
            }
            if (size != null && !size.isBlank()) predicates.add(builder.equal(root.join("variants").get("size"), size));
            if (color != null && !color.isBlank()) predicates.add(builder.equal(builder.lower(root.join("variants").get("color")), color.toLowerCase(Locale.ROOT)));
            if (fabric != null && !fabric.isBlank()) predicates.add(builder.like(builder.lower(root.join("variants").get("fabric")), "%" + fabric.trim().toLowerCase(Locale.ROOT) + "%"));
            if (Boolean.TRUE.equals(availableOnly)) {
                Join<Product, ProductVariant> availableVariant = root.join("variants", JoinType.INNER);
                predicates.add(builder.greaterThan(availableVariant.get("stockQuantity"), availableVariant.get("reservedQuantity")));
                predicates.add(builder.isTrue(availableVariant.get("active")));
            }
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}