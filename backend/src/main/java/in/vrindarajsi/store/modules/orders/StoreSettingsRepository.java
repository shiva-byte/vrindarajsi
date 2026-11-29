package in.vrindarajsi.store.modules.orders;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreSettingsRepository extends JpaRepository<StoreSettings, Short> {
    default Optional<StoreSettings> getSettings() { return findById((short) 1); }
}