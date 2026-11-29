package in.vrindarajsi.store.modules.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.UserRole;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class AuditQueryServiceTest {
    @Mock private AuditEventRepository events;

    private AuditQueryService service;

    @BeforeEach
    void setUp() {
        service = new AuditQueryService(events, new ObjectMapper());
    }

    @Test
    void projectsAuditFieldsAndUsesNewestFirstPagination() {
        AppUser actor = new AppUser("admin@example.test", "Store Admin", "hash", UserRole.STORE_ADMIN);
        AuditEvent event = new AuditEvent(actor, "PRODUCT_UPDATED", "Product", "product-1", "127.0.0.1",
                "{\"status\":\"DRAFT\"}", "{\"status\":\"PUBLISHED\"}");
        when(events.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(event)));

        var result = service.search(" ADMIN@example.test ", "product_updated", "product", null, null, 0, 25);

        assertEquals(1, result.events().getTotalElements());
        assertEquals("admin@example.test", result.events().getContent().get(0).actorEmail());
        assertEquals("PUBLISHED", result.events().getContent().get(0).newValue().path("status").asText());
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(events).findAll(any(Specification.class), pageable.capture());
        assertEquals(25, pageable.getValue().getPageSize());
        assertEquals(true, pageable.getValue().getSort().getOrderFor("createdAt").isDescending());
    }

    @Test
    void rejectsInvalidPageAndDateRangesBeforeQuerying() {
        Instant from = Instant.parse("2026-02-02T00:00:00Z");
        Instant to = Instant.parse("2026-02-01T00:00:00Z");

        assertThrows(ApiException.class, () -> service.search(null, null, null, null, null, -1, 25));
        assertThrows(ApiException.class, () -> service.search(null, null, null, from, to, 0, 25));

        verify(events, never()).findAll(any(Specification.class), any(Pageable.class));
    }
}