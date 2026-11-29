package in.vrindarajsi.store.modules.reviews;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.orders.CommerceOrder;
import in.vrindarajsi.store.modules.orders.OrderItemRepository;
import in.vrindarajsi.store.modules.orders.OrderItemSnapshot;
import in.vrindarajsi.store.modules.orders.OrderStatus;
import in.vrindarajsi.store.modules.orders.AuditEventService;
import in.vrindarajsi.store.modules.reviews.ReviewDtos.CreateRequest;
import in.vrindarajsi.store.modules.reviews.ReviewDtos.ReviewView;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {
    private final ReviewRepository reviews;
    private final AppUserRepository users;
    private final OrderItemRepository orderItems;
    private final AuditEventService audit;

    public ReviewService(ReviewRepository reviews, AppUserRepository users, OrderItemRepository orderItems, AuditEventService audit) {
        this.reviews = reviews;
        this.users = users;
        this.orderItems = orderItems;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ReviewView> published(String slug) { return reviews.findPublishedByProduct(slug, ReviewStatus.APPROVED).stream().map(this::view).toList(); }

    @Transactional(readOnly = true)
    public List<ReviewView> moderationQueue() { return reviews.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList(); }

    @Transactional
    public ReviewView create(String email, CreateRequest request) {
        AppUser customer = users.findByEmailIgnoreCase(email).filter(AppUser::isActive).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        OrderItemSnapshot item = orderItems.findById(request.orderItemId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order item was not found."));
        CommerceOrder order = item.getOrder();
        if (order.getCustomer() == null || !order.getCustomer().getId().equals(customer.getId())) throw new ApiException(HttpStatus.NOT_FOUND, "Order item was not found.");
        if (order.getOrderStatus() != OrderStatus.COMPLETED) throw new ApiException(HttpStatus.CONFLICT, "A verified review requires a completed order.");
        ProductReview review = new ProductReview(customer, item.getVariant().getProduct(), item, request.rating(), request.body().trim());
        return view(reviews.save(review));
    }

    @Transactional
    public ReviewView moderate(UUID reviewId, ReviewStatus status, String actorEmail, String ipAddress) {
        ProductReview review = reviews.findById(reviewId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Review was not found."));
        ReviewStatus previous = review.getStatus();
        review.moderate(status);
        ReviewView updated = view(review);
        audit.record(actorEmail, "REVIEW_MODERATED", "Review", reviewId.toString(), ipAddress, previous, status);
        return updated;
    }

    private ReviewView view(ProductReview review) {
        return new ReviewView(review.getId(), review.getProduct().getSlug(), review.getProduct().getName(), review.getCustomer().getDisplayName(), review.getRating(), review.getBody(), review.getStatus(), review.isVerifiedPurchase(), review.getCreatedAt());
    }
}