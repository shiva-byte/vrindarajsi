package in.vrindarajsi.store.modules.catalog;

public final class CloudinaryDtos {
    private CloudinaryDtos() { }
    public record UploadSignature(String cloudName, String apiKey, String folder, long timestamp, String signature) { }
}