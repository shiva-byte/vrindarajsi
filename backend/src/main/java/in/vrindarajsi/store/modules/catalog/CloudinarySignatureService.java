package in.vrindarajsi.store.modules.catalog;

import in.vrindarajsi.store.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CloudinarySignatureService {
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final String productFolder;
    private final Clock clock;

    @Autowired
    public CloudinarySignatureService(@Value("${integrations.cloudinary.cloud-name:}") String cloudName,
            @Value("${integrations.cloudinary.api-key:}") String apiKey,
            @Value("${integrations.cloudinary.api-secret:}") String apiSecret,
            @Value("${integrations.cloudinary.product-folder:vrindarajsi/products}") String productFolder) {
        this(cloudName, apiKey, apiSecret, productFolder, Clock.systemUTC());
    }

    CloudinarySignatureService(String cloudName, String apiKey, String apiSecret, String productFolder, Clock clock) {
        this.cloudName = cloudName;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.productFolder = productFolder;
        this.clock = clock;
    }

    public CloudinaryDtos.UploadSignature createProductUploadSignature() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Product media uploads are not configured.");
        }
        long timestamp = clock.instant().getEpochSecond();
        String signature = signature(Map.of("folder", productFolder, "timestamp", String.valueOf(timestamp)), apiSecret);
        return new CloudinaryDtos.UploadSignature(cloudName, apiKey, productFolder, timestamp, signature);
    }

    static String signature(Map<String, String> parameters, String secret) {
        String canonical = parameters.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + "=" + entry.getValue()).collect(java.util.stream.Collectors.joining("&"));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest((canonical + secret).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-1 is required by the Cloudinary signature protocol.", exception);
        }
    }
}