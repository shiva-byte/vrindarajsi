package in.vrindarajsi.store.modules.content;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StorefrontContentController {
    private final StorefrontContentService content;
    public StorefrontContentController(StorefrontContentService content) { this.content = content; }
    @GetMapping("/api/v1/storefront/sections") public List<ContentDtos.SectionView> publicSections() { return content.publicSections(); }
    @GetMapping("/api/v1/admin/storefront/sections") @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')") public List<ContentDtos.SectionView> adminSections() { return content.adminSections(); }
    @PutMapping("/api/v1/admin/storefront/sections/{sectionKey}") @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')") @ResponseStatus(HttpStatus.OK)
    public ContentDtos.SectionView save(@AuthenticationPrincipal String email, HttpServletRequest servletRequest, @PathVariable String sectionKey, @Valid @RequestBody ContentDtos.SectionRequest request) {
        if (!sectionKey.equals(request.sectionKey())) throw new in.vrindarajsi.store.common.ApiException(HttpStatus.BAD_REQUEST, "Section key does not match the route.");
        return content.save(email, servletRequest.getRemoteAddr(), request);
    }
}