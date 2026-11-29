package in.vrindarajsi.store.modules.catalog;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CloudinarySignatureController {
    private final CloudinarySignatureService signatures;
    public CloudinarySignatureController(CloudinarySignatureService signatures) { this.signatures = signatures; }

    @PostMapping("/api/v1/admin/media/signature")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public CloudinaryDtos.UploadSignature createProductUploadSignature() { return signatures.createProductUploadSignature(); }
}