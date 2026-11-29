package in.vrindarajsi.store.modules.orders;

import java.util.UUID;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent> {
	@Modifying
	@Query("delete from AuditEvent event where event.createdAt < :cutoff")
	int deleteOlderThan(@Param("cutoff") Instant cutoff);
}