package in.vrindarajsi.store.modules.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreCollectionRepository extends JpaRepository<StoreCollection, UUID> {
    List<StoreCollection> findAllByStatusOrderByNameAsc(CollectionStatus status);
    List<StoreCollection> findAllByFeaturedOnHomepageTrueAndStatusOrderByNameAsc(CollectionStatus status);
    Optional<StoreCollection> findBySlugAndStatus(String slug, CollectionStatus status);
    boolean existsBySlug(String slug);
}