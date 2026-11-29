package in.vrindarajsi.store.modules.customer;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, WishlistItem.Key> {
    @EntityGraph(attributePaths = {"variant", "variant.product", "variant.product.category"})
    @Query("select item from WishlistItem item where item.customer.id = :customerId order by item.createdAt desc")
    List<WishlistItem> findCustomerWishlist(@Param("customerId") UUID customerId);

    void deleteByCustomerIdAndVariantId(UUID customerId, UUID variantId);
}