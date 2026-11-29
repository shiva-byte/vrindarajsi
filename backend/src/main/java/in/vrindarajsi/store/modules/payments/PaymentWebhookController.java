package in.vrindarajsi.store.modules.payments;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentWebhookController {
    private final PaymentWebhookService webhooks;

    public PaymentWebhookController(PaymentWebhookService webhooks) { this.webhooks = webhooks; }

    @PostMapping("/api/v1/webhooks/razorpay")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void razorpay(@RequestHeader("X-Razorpay-Signature") String signature,
            @RequestHeader("X-Razorpay-Event-Id") String eventId, @RequestBody String payload) {
        webhooks.process(eventId, signature, payload);
    }
}