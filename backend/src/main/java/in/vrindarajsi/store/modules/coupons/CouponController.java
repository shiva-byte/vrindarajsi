package in.vrindarajsi.store.modules.coupons;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
public class CouponController {
    private final CouponService coupons;

    public CouponController(CouponService coupons) { this.coupons = coupons; }

    @GetMapping("/api/v1/admin/coupons")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public List<CouponDtos.CouponView> list() { return coupons.list(); }

    @PostMapping("/api/v1/admin/coupons")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CouponDtos.CouponView create(@AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CouponDtos.CouponRequest request) { return coupons.create(request, actorEmail, servletRequest.getRemoteAddr()); }

    @PutMapping("/api/v1/admin/coupons/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public CouponDtos.CouponView update(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody CouponDtos.CouponRequest request) { return coupons.update(id, request, actorEmail, servletRequest.getRemoteAddr()); }

    @PatchMapping("/api/v1/admin/coupons/{id}/active")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER')")
    public CouponDtos.CouponView setActive(@PathVariable UUID id, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @RequestBody java.util.Map<String, Boolean> body) { return coupons.setActive(id, Boolean.TRUE.equals(body.get("active")), actorEmail, servletRequest.getRemoteAddr()); }

    @PostMapping("/api/v1/coupons/validate")
    public CouponDtos.CouponQuote validate(@AuthenticationPrincipal String email, @Valid @RequestBody CouponDtos.ValidateCouponRequest request) { return coupons.validate(email, request.cartId(), request.code()); }
}