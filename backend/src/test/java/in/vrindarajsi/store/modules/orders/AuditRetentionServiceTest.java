package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditRetentionServiceTest {
    @Mock private AuditEventRepository events;

    @Test
    void doesNotDeleteAuditEventsUntilRetentionPolicyIsConfigured() {
        AuditRetentionService service = new AuditRetentionService(events, 0, Clock.systemUTC());

        assertEquals(0, service.purgeExpired());

        verify(events, never()).deleteOlderThan(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deletesOnlyEventsOlderThanConfiguredRetentionWindow() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-01T00:00:00Z"), ZoneOffset.UTC);
        Instant expectedCutoff = Instant.parse("2026-10-02T00:00:00Z");
        AuditRetentionService service = new AuditRetentionService(events, 30, clock);
        when(events.deleteOlderThan(expectedCutoff)).thenReturn(3);

        assertEquals(3, service.purgeExpired());

        verify(events).deleteOlderThan(expectedCutoff);
    }
}