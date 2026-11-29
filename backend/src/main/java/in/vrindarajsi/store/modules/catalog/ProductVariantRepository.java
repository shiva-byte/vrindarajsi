package in.vrindarajsi.store.modules.catalog;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.QueryHint;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {
    @org.springframework.data.jpa.repository.Query("select count(variant) from ProductVariant variant where variant.active = true and variant.stockQuantity <= variant.reservedQuantity")
    long countOutOfStockVariants();

    @org.springframework.data.jpa.repository.Query("select count(variant) from ProductVariant variant where variant.active = true and variant.stockQuantity - variant.reservedQuantity <= variant.lowStockThreshold")
    long countLowStockVariants();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @org.springframework.data.jpa.repository.Query("select variant from ProductVariant variant where variant.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") UUID id);
}