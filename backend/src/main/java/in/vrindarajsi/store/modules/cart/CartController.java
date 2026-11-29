package in.vrindarajsi.store.modules.cart;

import in.vrindarajsi.store.modules.cart.CartDtos.AddItemRequest;
import in.vrindarajsi.store.modules.cart.CartDtos.CartView;
import in.vrindarajsi.store.modules.cart.CartDtos.QuantityRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/v1/carts")
public class CartController {
    private final CartService carts;

    public CartController(CartService carts) { this.carts = carts; }

    @PostMapping
    public ResponseEntity<CartView> create(@AuthenticationPrincipal String customerEmail) {
        CartView cart = carts.createCart(customerEmail);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cart.id()).toUri();
        return ResponseEntity.created(location).body(cart);
    }

    @GetMapping("/{cartId}")
    public CartView get(@PathVariable UUID cartId, @AuthenticationPrincipal String customerEmail) { return carts.getCart(cartId, customerEmail); }

    @PostMapping("/{cartId}/items")
    public CartView addItem(@PathVariable UUID cartId, @AuthenticationPrincipal String customerEmail, @Valid @RequestBody AddItemRequest request) {
        return carts.addItem(cartId, customerEmail, request);
    }

    @PutMapping("/{cartId}/items/{itemId}")
    public CartView updateItem(@PathVariable UUID cartId, @PathVariable UUID itemId, @AuthenticationPrincipal String customerEmail, @Valid @RequestBody QuantityRequest request) {
        return carts.updateQuantity(cartId, itemId, customerEmail, request.quantity());
    }

    @DeleteMapping("/{cartId}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@PathVariable UUID cartId, @PathVariable UUID itemId, @AuthenticationPrincipal String customerEmail) {
        carts.removeItem(cartId, itemId, customerEmail);
    }
}