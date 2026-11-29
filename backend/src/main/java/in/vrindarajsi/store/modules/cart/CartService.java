package in.vrindarajsi.store.modules.cart;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.catalog.Product;
import in.vrindarajsi.store.modules.catalog.ProductStatus;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import in.vrindarajsi.store.modules.catalog.ProductVariantRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductVariantRepository variants;
    private final AppUserRepository users;

    public CartService(CartRepository carts, CartItemRepository cartItems, ProductVariantRepository variants, AppUserRepository users) {
        this.carts = carts;
        this.cartItems = cartItems;
        this.variants = variants;
        this.users = users;
    }

    @Transactional
    public CartDtos.CartView createCart(String customerEmail) {
        String authenticatedEmail = anonymous(customerEmail) ? null : customerEmail;
        AppUser customer = authenticatedEmail == null ? null : users.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        Cart cart = carts.save(new Cart(customer, Instant.now().plus(14, ChronoUnit.DAYS)));
        return view(cart);
    }

    @Transactional(readOnly = true)
    public CartDtos.CartView getCart(UUID cartId, String customerEmail) {
        return view(requireCart(cartId, customerEmail));
    }

    @Transactional
    public CartDtos.CartView addItem(UUID cartId, String customerEmail, CartDtos.AddItemRequest request) {
        Cart cart = requireCart(cartId, customerEmail);
        ProductVariant variant = variants.findById(request.variantId()).orElseThrow(() -> notFound("Variant"));
        requirePurchasable(variant);
        CartItem existing = cartItems.findByCartIdAndVariantId(cartId, variant.getId()).orElse(null);
        int nextQuantity = request.quantity() + (existing == null ? 0 : existing.getQuantity());
        if (nextQuantity > variant.getAvailableQuantity()) throw new ApiException(HttpStatus.CONFLICT, "Requested quantity exceeds available inventory.");
        if (existing == null) cart.addItem(new CartItem(variant, nextQuantity));
        else existing.setQuantity(nextQuantity);
        cart.touch();
        return view(cart);
    }

    @Transactional
    public CartDtos.CartView updateQuantity(UUID cartId, UUID itemId, String customerEmail, int quantity) {
        Cart cart = requireCart(cartId, customerEmail);
        CartItem item = cart.getItems().stream().filter(candidate -> candidate.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> notFound("Cart item"));
        requirePurchasable(item.getVariant());
        if (quantity > item.getVariant().getAvailableQuantity()) throw new ApiException(HttpStatus.CONFLICT, "Requested quantity exceeds available inventory.");
        item.setQuantity(quantity);
        cart.touch();
        return view(cart);
    }

    @Transactional
    public CartDtos.CartView removeItem(UUID cartId, UUID itemId, String customerEmail) {
        Cart cart = requireCart(cartId, customerEmail);
        CartItem item = cart.getItems().stream().filter(candidate -> candidate.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> notFound("Cart item"));
        cart.removeItem(item);
        return view(cart);
    }

    private Cart requireCart(UUID cartId, String customerEmail) {
        Cart cart = carts.findByIdAndExpiresAtAfter(cartId, Instant.now()).orElseThrow(() -> notFound("Cart"));
        String authenticatedEmail = anonymous(customerEmail) ? null : customerEmail;
        if (cart.getCustomer() != null && (authenticatedEmail == null || !cart.getCustomer().getEmail().equalsIgnoreCase(authenticatedEmail))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This cart does not belong to the current customer.");
        }
        return cart;
    }

    private boolean anonymous(String email) { return email == null || email.equals("anonymousUser"); }

    private void requirePurchasable(ProductVariant variant) {
        Product product = variant.getProduct();
        if (!variant.isActive() || product.getStatus() != ProductStatus.PUBLISHED) throw notFound("Variant");
        if (variant.getAvailableQuantity() <= 0) throw new ApiException(HttpStatus.CONFLICT, "This variant is out of stock.");
    }

    private CartDtos.CartView view(Cart cart) {
        List<CartDtos.CartItemView> items = cart.getItems().stream().map(item -> {
            ProductVariant variant = item.getVariant();
            var primaryMedia = variant.getProduct().getMedia().stream()
                    .filter(media -> media.getMediaType() == in.vrindarajsi.store.modules.catalog.MediaType.IMAGE)
                    .min(java.util.Comparator.comparingInt(in.vrindarajsi.store.modules.catalog.ProductMedia::getSortOrder))
                    .orElse(null);
            return new CartDtos.CartItemView(item.getId(), variant.getId(), variant.getProduct().getName(), variant.getSku(), variant.getSize(), variant.getColor(), primaryMedia == null ? null : primaryMedia.getMediaUrl(), primaryMedia == null ? null : primaryMedia.getAltText(), variant.getSellingPriceMinor(), variant.getCurrency(), item.getQuantity(), variant.getAvailableQuantity());
        }).toList();
        int count = items.stream().mapToInt(CartDtos.CartItemView::quantity).sum();
        long subtotal = items.stream().mapToLong(item -> Math.multiplyExact(item.unitPriceMinor(), item.quantity())).reduce(0L, Math::addExact);
        String currency = items.stream().map(CartDtos.CartItemView::currency).distinct().reduce((first, second) -> {
            throw new ApiException(HttpStatus.CONFLICT, "Cart contains products in multiple currencies.");
        }).orElse(null);
        return new CartDtos.CartView(cart.getId(), items, count, subtotal, currency, cart.getExpiresAt());
    }

    private ApiException notFound(String resource) { return new ApiException(HttpStatus.NOT_FOUND, resource + " was not found."); }
}