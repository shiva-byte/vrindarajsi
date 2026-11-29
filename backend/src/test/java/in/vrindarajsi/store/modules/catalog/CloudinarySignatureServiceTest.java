package in.vrindarajsi.store.modules.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import in.vrindarajsi.store.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CloudinarySignatureServiceTest {
    @Test
    void signsOnlyTheConfiguredFolderAndTimestamp() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);
        CloudinarySignatureService service = new CloudinarySignatureService("cloud-name", "public-key", "private-secret", "vrindarajsi/products", clock);

        CloudinaryDtos.UploadSignature signature = service.createProductUploadSignature();

        assertEquals(1767323045L, signature.timestamp());
        assertEquals("cloud-name", signature.cloudName());
        assertEquals("public-key", signature.apiKey());
        assertEquals("vrindarajsi/products", signature.folder());
        assertEquals(CloudinarySignatureService.signature(java.util.Map.of("folder", signature.folder(), "timestamp", String.valueOf(signature.timestamp())), "private-secret"), signature.signature());
    }

    @Test
    void refusesToCreateSignaturesWithoutAllProviderCredentials() {
        CloudinarySignatureService service = new CloudinarySignatureService("", "public-key", "", "products", Clock.systemUTC());

        assertThrows(ApiException.class, service::createProductUploadSignature);
    }
}