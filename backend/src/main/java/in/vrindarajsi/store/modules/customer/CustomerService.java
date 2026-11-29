package in.vrindarajsi.store.modules.customer;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.catalog.MediaType;
import in.vrindarajsi.store.modules.catalog.ProductStatus;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import in.vrindarajsi.store.modules.catalog.ProductVariantRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private final AppUserRepository users;
    private final CustomerAddressRepository addresses;
    private final WishlistItemRepository wishlist;
    private final ProductVariantRepository variants;

    public CustomerService(AppUserRepository users, CustomerAddressRepository addresses, WishlistItemRepository wishlist, ProductVariantRepository variants) {
        this.users = users;
        this.addresses = addresses;
        this.wishlist = wishlist;
        this.variants = variants;
    }

    @Transactional(readOnly = true)
    public CustomerDtos.ProfileView profile(String email) { return profileView(requireUser(email)); }

    @Transactional
    public CustomerDtos.ProfileView updateProfile(String email, CustomerDtos.ProfileUpdate request) {
        AppUser user = requireUser(email);
        user.updateDisplayName(request.displayName().trim());
        return profileView(user);
    }

    @Transactional(readOnly = true)
    public List<CustomerDtos.AddressView> addresses(String email) {
        AppUser user = requireUser(email);
        return addresses.findAllByCustomerIdOrderByCreatedAtDesc(user.getId()).stream().map(this::addressView).toList();
    }

    @Transactional
    public CustomerDtos.AddressView addAddress(String email, CustomerDtos.AddressRequest request) {
        AppUser user = requireUser(email);
        boolean makeDefault = request.defaultAddress() || addresses.countByCustomerId(user.getId()) == 0;
        if (makeDefault) clearDefault(user.getId());
        CustomerAddress address = new CustomerAddress(user, request.recipientName().trim(), request.phone().trim(), request.addressLine().trim(), request.city().trim(), request.region().trim(), request.postalCode().trim(), request.countryCode().trim().toUpperCase(java.util.Locale.ROOT), makeDefault);
        return addressView(addresses.save(address));
    }

    @Transactional
    public CustomerDtos.AddressView updateAddress(String email, UUID addressId, CustomerDtos.AddressRequest request) {
        AppUser user = requireUser(email);
        CustomerAddress address = addresses.findByIdAndCustomerId(addressId, user.getId()).orElseThrow(() -> notFound("Address"));
        if (request.defaultAddress()) clearDefault(user.getId());
        address.update(request.recipientName().trim(), request.phone().trim(), request.addressLine().trim(), request.city().trim(), request.region().trim(), request.postalCode().trim(), request.countryCode().trim().toUpperCase(java.util.Locale.ROOT), request.defaultAddress());
        return addressView(address);
    }

    @Transactional
    public void removeAddress(String email, UUID addressId) {
        AppUser user = requireUser(email);
        CustomerAddress address = addresses.findByIdAndCustomerId(addressId, user.getId()).orElseThrow(() -> notFound("Address"));
        if (address.isDefaultAddress()) throw new ApiException(HttpStatus.CONFLICT, "Choose another default address before removing this one.");
        addresses.delete(address);
    }

    @Transactional(readOnly = true)
    public List<CustomerDtos.WishlistItemView> wishlist(String email) {
        AppUser user = requireUser(email);
        return wishlist.findCustomerWishlist(user.getId()).stream().map(this::wishlistView).toList();
    }

    @Transactional
    public CustomerDtos.WishlistItemView addWishlist(String email, UUID variantId) {
        AppUser user = requireUser(email);
        ProductVariant variant = variants.findById(variantId).orElseThrow(() -> notFound("Product variant"));
        if (variant.getProduct().getStatus() != ProductStatus.PUBLISHED || !variant.isActive()) throw notFound("Product variant");
        WishlistItem item = wishlist.findCustomerWishlist(user.getId()).stream().filter(entry -> entry.getVariant().getId().equals(variantId)).findFirst().orElseGet(() -> wishlist.save(new WishlistItem(user, variant)));
        return wishlistView(item);
    }

    @Transactional
    public void removeWishlist(String email, UUID variantId) {
        AppUser user = requireUser(email);
        wishlist.deleteByCustomerIdAndVariantId(user.getId(), variantId);
    }

    private void clearDefault(UUID customerId) {
        addresses.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream().filter(CustomerAddress::isDefaultAddress)
                .forEach(address -> address.update(address.getRecipientName(), address.getPhone(), address.getAddressLine(), address.getCity(), address.getRegion(), address.getPostalCode(), address.getCountryCode(), false));
    }

    private CustomerDtos.ProfileView profileView(AppUser user) { return new CustomerDtos.ProfileView(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), user.isEmailVerified()); }
    private CustomerDtos.AddressView addressView(CustomerAddress address) { return new CustomerDtos.AddressView(address.getId(), address.getRecipientName(), address.getPhone(), address.getAddressLine(), address.getCity(), address.getRegion(), address.getPostalCode(), address.getCountryCode(), address.isDefaultAddress(), address.getCreatedAt()); }
    private CustomerDtos.WishlistItemView wishlistView(WishlistItem item) {
        ProductVariant variant = item.getVariant();
        var image = variant.getProduct().getMedia().stream().filter(media -> media.getMediaType() == MediaType.IMAGE)
                .min(java.util.Comparator.comparingInt(in.vrindarajsi.store.modules.catalog.ProductMedia::getSortOrder)).orElse(null);
        return new CustomerDtos.WishlistItemView(variant.getId(), variant.getProduct().getName(), variant.getProduct().getSlug(), variant.getSku(), variant.getSize(), variant.getColor(), variant.getSellingPriceMinor(), variant.getCurrency(), variant.getAvailableQuantity(), image == null ? null : image.getMediaUrl(), image == null ? null : image.getAltText());
    }
    private AppUser requireUser(String email) {
        if (email == null || email.equals("anonymousUser")) throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        return users.findByEmailIgnoreCase(email).filter(AppUser::isActive).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
    }
    private ApiException notFound(String resource) { return new ApiException(HttpStatus.NOT_FOUND, resource + " was not found."); }
}