package in.vrindarajsi.store.modules.orders;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShiprocketWebhookController {
    private final ShiprocketTrackingService tracking;
    public ShiprocketWebhookController(ShiprocketTrackingService tracking) { this.tracking = tracking; }

    @PostMapping("/api/v1/webhooks/delivery-status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receive(@RequestHeader("x-api-key") String token, @RequestBody String rawPayload) {
        tracking.process(token, rawPayload);
    }
}