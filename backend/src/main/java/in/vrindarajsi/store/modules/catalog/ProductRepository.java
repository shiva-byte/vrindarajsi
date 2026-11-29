package in.vrindarajsi.store.modules.catalog;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.QueryHint;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @EntityGraph(attributePaths = {"category"})
    @Query("select distinct product from Product product where product.slug = :slug and product.status = :status")
    Optional<Product> findPublishedBySlug(@Param("slug") String slug, @Param("status") ProductStatus status);

    boolean existsBySlug(String slug);
}