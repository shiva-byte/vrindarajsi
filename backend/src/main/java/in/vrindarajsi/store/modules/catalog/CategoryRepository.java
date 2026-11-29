package in.vrindarajsi.store.modules.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findAllByVisibleTrueAndArchivedFalseOrderBySortOrderAscNameAsc();
    List<Category> findAllByOrderBySortOrderAscNameAsc();
    Optional<Category> findBySlugAndVisibleTrueAndArchivedFalse(String slug);
    boolean existsBySlug(String slug);
}