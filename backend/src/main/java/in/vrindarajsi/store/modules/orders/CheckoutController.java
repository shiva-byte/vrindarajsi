package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutQuoteRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutQuoteView;
import in.vrindarajsi.store.modules.orders.OrderDtos.PlaceOrderRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.PlaceOrderView;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CheckoutController {
    private final CheckoutQuoteService quotes;
    private final CheckoutOrderService orders;

    public CheckoutController(CheckoutQuoteService quotes, CheckoutOrderService orders) { this.quotes = quotes; this.orders = orders; }

    @PostMapping("/api/v1/checkout/quotes")
    public CheckoutQuoteView quote(@AuthenticationPrincipal String customerEmail, @Valid @RequestBody CheckoutQuoteRequest request) {
        return quotes.quote(request, customerEmail);
    }

    @PostMapping("/api/v1/checkout/orders")
    public PlaceOrderView createOrder(@RequestHeader("Idempotency-Key") String idempotencyKey, @AuthenticationPrincipal String customerEmail,
            HttpServletRequest servletRequest, @Valid @RequestBody PlaceOrderRequest request) {
        return orders.placeOrder(idempotencyKey, customerEmail, servletRequest.getRemoteAddr(), request);
    }

}