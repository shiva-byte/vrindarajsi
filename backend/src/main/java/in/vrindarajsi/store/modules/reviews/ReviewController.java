package in.vrindarajsi.store.modules.reviews;

import in.vrindarajsi.store.modules.reviews.ReviewDtos.CreateRequest;
import in.vrindarajsi.store.modules.reviews.ReviewDtos.ModerationRequest;
import in.vrindarajsi.store.modules.reviews.ReviewDtos.ReviewView;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReviewController {
    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) { this.reviews = reviews; }

    @GetMapping("/api/v1/products/{slug}/reviews")
    public List<ReviewView> published(@PathVariable String slug) { return reviews.published(slug); }

    @PostMapping("/api/v1/customer/reviews")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewView create(@AuthenticationPrincipal String email, @Valid @RequestBody CreateRequest request) { return reviews.create(email, request); }

    @GetMapping("/api/v1/admin/reviews")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public List<ReviewView> queue() { return reviews.moderationQueue(); }

    @PatchMapping("/api/v1/admin/reviews/{reviewId}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ReviewView moderate(@PathVariable UUID reviewId, @AuthenticationPrincipal String actorEmail, HttpServletRequest servletRequest, @Valid @RequestBody ModerationRequest request) { return reviews.moderate(reviewId, request.status(), actorEmail, servletRequest.getRemoteAddr()); }
}