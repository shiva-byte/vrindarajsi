package in.vrindarajsi.store.modules.customer;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerController {
    private final CustomerService customers;

    public CustomerController(CustomerService customers) { this.customers = customers; }

    @GetMapping("/profile")
    public CustomerDtos.ProfileView profile(@AuthenticationPrincipal String email) { return customers.profile(email); }

    @PutMapping("/profile")
    public CustomerDtos.ProfileView updateProfile(@AuthenticationPrincipal String email, @Valid @RequestBody CustomerDtos.ProfileUpdate request) { return customers.updateProfile(email, request); }

    @GetMapping("/addresses")
    public List<CustomerDtos.AddressView> addresses(@AuthenticationPrincipal String email) { return customers.addresses(email); }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerDtos.AddressView addAddress(@AuthenticationPrincipal String email, @Valid @RequestBody CustomerDtos.AddressRequest request) { return customers.addAddress(email, request); }

    @PutMapping("/addresses/{addressId}")
    public CustomerDtos.AddressView updateAddress(@AuthenticationPrincipal String email, @PathVariable UUID addressId, @Valid @RequestBody CustomerDtos.AddressRequest request) { return customers.updateAddress(email, addressId, request); }

    @DeleteMapping("/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAddress(@AuthenticationPrincipal String email, @PathVariable UUID addressId) { customers.removeAddress(email, addressId); }

    @GetMapping("/wishlist")
    public List<CustomerDtos.WishlistItemView> wishlist(@AuthenticationPrincipal String email) { return customers.wishlist(email); }

    @PostMapping("/wishlist")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerDtos.WishlistItemView addWishlist(@AuthenticationPrincipal String email, @Valid @RequestBody CustomerDtos.WishlistAddRequest request) { return customers.addWishlist(email, request.variantId()); }

    @DeleteMapping("/wishlist/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeWishlist(@AuthenticationPrincipal String email, @PathVariable UUID variantId) { customers.removeWishlist(email, variantId); }
}