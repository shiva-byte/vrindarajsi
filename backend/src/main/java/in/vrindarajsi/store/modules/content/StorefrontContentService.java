package in.vrindarajsi.store.modules.content;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StorefrontContentService {
    private final StorefrontSectionRepository sections;
    private final AppUserRepository users;
    private final ObjectMapper objectMapper;
    private final AuditEventService audit;

    public StorefrontContentService(StorefrontSectionRepository sections, AppUserRepository users, ObjectMapper objectMapper, AuditEventService audit) { this.sections = sections; this.users = users; this.objectMapper = objectMapper; this.audit = audit; }
    @Transactional(readOnly = true) public List<ContentDtos.SectionView> publicSections() { return sections.findAllByVisibleTrueOrderBySortOrderAsc().stream().map(this::view).toList(); }
    @Transactional(readOnly = true) public List<ContentDtos.SectionView> adminSections() { return sections.findAllByOrderBySortOrderAsc().stream().map(this::view).toList(); }

    @Transactional
    public ContentDtos.SectionView save(String email, String ipAddress, ContentDtos.SectionRequest request) {
        AppUser actor = users.findByEmailIgnoreCase(email).filter(AppUser::isActive).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        if (request.visible() && request.content().isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Visible storefront sections require approved content.");
        String content;
        try { content = objectMapper.writeValueAsString(request.content()); }
        catch (JsonProcessingException exception) { throw new ApiException(HttpStatus.BAD_REQUEST, "Section content is invalid."); }
        StorefrontSection section = sections.findBySectionKey(request.sectionKey()).orElse(null);
        ContentDtos.SectionView previous = section == null ? null : view(section);
        if (section == null) section = new StorefrontSection(request.sectionKey(), request.title().trim(), content, request.visible(), request.sortOrder(), actor);
        else section.update(request.title().trim(), content, request.visible(), request.sortOrder(), actor);
        ContentDtos.SectionView updated = view(sections.save(section));
        audit.record(email, "STOREFRONT_SECTION_SAVED", "StorefrontSection", request.sectionKey(), ipAddress, previous, updated);
        return updated;
    }

    private ContentDtos.SectionView view(StorefrontSection section) {
        try { return new ContentDtos.SectionView(section.getId(), section.getSectionKey(), section.getTitle(), objectMapper.readValue(section.getContent(), new TypeReference<Map<String, Object>>() { }), section.isVisible(), section.getSortOrder(), section.getUpdatedAt()); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("Stored storefront section is invalid.", exception); }
    }
}