package in.vrindarajsi.store.modules.content;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StorefrontSectionRepository extends JpaRepository<StorefrontSection, UUID> {
    Optional<StorefrontSection> findBySectionKey(String sectionKey);
    List<StorefrontSection> findAllByVisibleTrueOrderBySortOrderAsc();
    List<StorefrontSection> findAllByOrderBySortOrderAsc();
}