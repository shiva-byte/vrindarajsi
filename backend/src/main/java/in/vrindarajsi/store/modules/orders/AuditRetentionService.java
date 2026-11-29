package in.vrindarajsi.store.modules.orders;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditRetentionService {
    private final AuditEventRepository events;
    private final int retentionDays;
    private final Clock clock;

    @Autowired
    public AuditRetentionService(AuditEventRepository events, @Value("${app.audit.retention-days:0}") int retentionDays) {
        this(events, retentionDays, Clock.systemUTC());
    }

    AuditRetentionService(AuditEventRepository events, int retentionDays, Clock clock) {
        this.events = events;
        this.retentionDays = retentionDays;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "UTC")
    @Transactional
    public int purgeExpired() {
        if (retentionDays < 1) return 0;
        Instant cutoff = clock.instant().minus(retentionDays, ChronoUnit.DAYS);
        return events.deleteOlderThan(cutoff);
    }
}