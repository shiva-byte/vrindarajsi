package in.vrindarajsi.store.modules.reviews;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<ProductReview, UUID> {
    @Query("select review from ProductReview review where review.product.slug = :slug and review.status = :status order by review.createdAt desc")
    @EntityGraph(attributePaths = {"customer", "product"})
    List<ProductReview> findPublishedByProduct(@Param("slug") String slug, @Param("status") ReviewStatus status);

    @EntityGraph(attributePaths = {"customer", "product", "orderItem"})
    List<ProductReview> findAllByOrderByCreatedAtDesc();
}