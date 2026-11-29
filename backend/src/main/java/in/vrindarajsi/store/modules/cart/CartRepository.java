package in.vrindarajsi.store.modules.cart;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface CartRepository extends JpaRepository<Cart, UUID> {
    @EntityGraph(attributePaths = {"customer", "items", "items.variant", "items.variant.product", "items.variant.product.category"})
    Optional<Cart> findByIdAndExpiresAtAfter(UUID id, Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select distinct cart from Cart cart left join fetch cart.items item left join fetch item.variant variant left join fetch variant.product where cart.id = :id and cart.expiresAt > CURRENT_TIMESTAMP")
    Optional<Cart> findByIdForCheckout(@Param("id") UUID id);
}