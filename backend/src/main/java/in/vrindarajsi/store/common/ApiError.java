package in.vrindarajsi.store.common;

import java.time.Instant;
import java.util.List;

public record ApiError(boolean success, String message, List<String> errors, Instant timestamp) {
    public static ApiError of(String message, List<String> errors) {
        return new ApiError(false, message, errors, Instant.now());
    }
}