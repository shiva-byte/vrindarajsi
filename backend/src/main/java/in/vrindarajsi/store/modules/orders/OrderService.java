package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.orders.OrderDtos.OrderItemView;
import in.vrindarajsi.store.modules.orders.OrderDtos.OrderView;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnLineRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnLineView;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnRequestCreate;
import in.vrindarajsi.store.modules.orders.OrderDtos.ReturnView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final ReturnRequestRepository returns;
    private final ReturnRequestItemRepository returnItems;
    private final AppUserRepository users;
    private final StoreSettingsRepository settings;
    private final AuditEventService audit;

    public OrderService(OrderRepository orders, OrderItemRepository orderItems, ReturnRequestRepository returns,
            ReturnRequestItemRepository returnItems, AppUserRepository users, StoreSettingsRepository settings, AuditEventService audit) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.returns = returns;
        this.returnItems = returnItems;
        this.users = users;
        this.settings = settings;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<OrderView> customerOrders(String email) {
        AppUser customer = requireUser(email);
        return orders.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId(), PageRequest.of(0, 100))
                .getContent().stream().map(this::orderView).toList();
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<OrderView> adminOrders(int page, int pageSize, OrderStatus status) {
        validatePage(page, pageSize);
        var result = status == null
                ? orders.findAllByOrderByCreatedAtDesc(PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")))
                : orders.findAll((root, query, builder) -> builder.equal(root.get("orderStatus"), status), PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return result.map(this::orderView);
    }

    @Transactional
    public OrderView updateFulfillment(UUID orderId, String actorEmail, String ipAddress, OrderStatus nextStatus, String note) {
        CommerceOrder order = orders.findById(orderId).orElseThrow(() -> notFound("Order"));
        OrderStatus previous = order.getOrderStatus();
        validateTransition(order, nextStatus);
        order.updateFulfillmentStatus(nextStatus);
        audit.record(actorEmail, "ORDER_STATUS_CHANGED", "Order", orderId.toString(), ipAddress, new OrderState(previous), new OrderState(nextStatus, note));
        return orderView(order);
    }

    @Transactional
    public ReturnView createReturn(String email, ReturnRequestCreate request) {
        AppUser customer = requireUser(email);
        CommerceOrder order = orders.findById(request.orderId()).orElseThrow(() -> notFound("Order"));
        if (order.getCustomer() == null || !order.getCustomer().getId().equals(customer.getId())) throw new ApiException(HttpStatus.NOT_FOUND, "Order was not found.");
        if (order.getOrderStatus() != OrderStatus.DELIVERED && order.getOrderStatus() != OrderStatus.COMPLETED) throw new ApiException(HttpStatus.CONFLICT, "Returns can only be requested for delivered orders.");
        int returnWindow = settings.getSettings().map(StoreSettings::getReturnWindowDays).orElse(null) == null
                ? -1 : settings.getSettings().orElseThrow().getReturnWindowDays();
        if (returnWindow < 1) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The store return window is not configured.");
        if (order.getCreatedAt().plusSeconds(returnWindow * 86400L).isBefore(Instant.now())) throw new ApiException(HttpStatus.CONFLICT, "This order is outside the configured return window.");
        if (request.items().stream().map(ReturnLineRequest::orderItemId).distinct().count() != request.items().size()) throw new ApiException(HttpStatus.BAD_REQUEST, "A return item may only be listed once.");

        List<OrderItemSnapshot> lines = request.items().stream().map(line -> {
            OrderItemSnapshot item = orderItems.findById(line.orderItemId()).orElseThrow(() -> notFound("Order item"));
            if (!item.getOrder().getId().equals(order.getId())) throw new ApiException(HttpStatus.BAD_REQUEST, "Return item does not belong to this order.");
            if (line.quantity() > item.getQuantity()) throw new ApiException(HttpStatus.BAD_REQUEST, "Return quantity exceeds the purchased quantity.");
            if (returnItems.existsByOrderItemId(item.getId())) throw new ApiException(HttpStatus.CONFLICT, "A return request already exists for this order item.");
            return item;
        }).toList();

        ReturnRequest requestEntity = returns.save(new ReturnRequest(order, customer, request.reason().trim()));
        for (int index = 0; index < lines.size(); index++) requestEntity.addItem(new ReturnRequestItem(lines.get(index), request.items().get(index).quantity()));
        return returnView(requestEntity);
    }

    @Transactional(readOnly = true)
    public List<ReturnView> customerReturns(String email) {
        AppUser customer = requireUser(email);
        return returns.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream().map(this::returnView).toList();
    }

    @Transactional(readOnly = true)
    public List<ReturnView> adminReturns() {
        return returns.findAllByOrderByCreatedAtDesc().stream().map(this::returnView).toList();
    }

    @Transactional
    public ReturnView updateReturnStatus(UUID returnId, String actorEmail, String ipAddress, String nextStatus, String note) {
        ReturnRequest request = returns.findById(returnId).orElseThrow(() -> notFound("Return request"));
        String oldStatus = request.getStatus();
        validateReturnTransition(oldStatus, nextStatus);
        request.updateStatus(nextStatus, note);
        audit.record(actorEmail, "RETURN_STATUS_CHANGED", "ReturnRequest", returnId.toString(), ipAddress, new ReturnState(oldStatus), new ReturnState(nextStatus, note));
        return returnView(request);
    }

    private void validateTransition(CommerceOrder order, OrderStatus next) {
        OrderStatus current = order.getOrderStatus();
        boolean allowed = switch (current) {
            case PENDING_PAYMENT -> next == OrderStatus.CANCELLED;
            case CONFIRMED -> next == OrderStatus.PROCESSING || next == OrderStatus.CANCELLED;
            case PROCESSING -> next == OrderStatus.CANCELLED;
            case DELIVERED -> next == OrderStatus.COMPLETED;
            case SHIPPED, COMPLETED, CANCELLED, RETURNED -> false;
        };
        if (!allowed) throw new ApiException(HttpStatus.CONFLICT, "That fulfillment transition is not permitted; shipment events are managed separately.");
        if (next != OrderStatus.CANCELLED && order.getPaymentStatus() != PaymentStatus.PAID) throw new ApiException(HttpStatus.CONFLICT, "Unpaid orders cannot enter fulfillment.");
    }

    private void validateReturnTransition(String current, String next) {
        boolean allowed = switch (current) {
            case "REQUESTED" -> next.equals("APPROVED") || next.equals("REJECTED") || next.equals("CANCELLED");
            case "APPROVED" -> next.equals("PICKUP_SCHEDULED") || next.equals("RECEIVED") || next.equals("CANCELLED");
            case "PICKUP_SCHEDULED" -> next.equals("RECEIVED") || next.equals("CANCELLED");
            default -> false;
        };
        if (!allowed) throw new ApiException(HttpStatus.CONFLICT, "That return status transition is not permitted.");
    }

    private OrderView orderView(CommerceOrder order) {
        List<OrderItemView> items = orderItems.findAllByOrderId(order.getId()).stream()
            .map(item -> new OrderItemView(item.getId(), item.getProductNameSnapshot(), item.getSkuSnapshot(), item.getVariantSnapshot(), item.getUnitPriceMinor(), item.getDiscountMinor(), item.getTaxMinor(), item.getQuantity())).toList();
        String email = order.getCustomer() == null ? order.getGuestEmail() : order.getCustomer().getEmail();
        return new OrderView(order.getId(), order.getOrderNumber(), email, order.getGuestPhone(), order.getOrderStatus(), order.getPaymentStatus(), order.getCurrency(), order.getSubtotalMinor(), order.getDiscountMinor(), order.getTaxMinor(), order.getShippingMinor(), order.getTotalMinor(), order.getCreatedAt(), items);
    }

    private ReturnView returnView(ReturnRequest request) {
        List<ReturnLineView> items = request.getItems().stream()
                .map(item -> new ReturnLineView(item.getOrderItem().getId(), item.getOrderItem().getProductNameSnapshot(), item.getQuantity())).toList();
        long eligibleRefundMinor = request.getItems().stream().mapToLong(ReturnRefundCalculator::eligibleAmount).sum();
        return new ReturnView(request.getId(), request.getOrder().getOrderNumber(), request.getReason(), request.getStatus(), request.getOrder().getCurrency(), eligibleRefundMinor, request.getCreatedAt(), items);
    }

    private AppUser requireUser(String email) {
        if (email == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        return users.findByEmailIgnoreCase(email).filter(AppUser::isActive).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
    }

    private void validatePage(int page, int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be non-negative and pageSize must be between 1 and 100.");
    }

    private ApiException notFound(String resource) { return new ApiException(HttpStatus.NOT_FOUND, resource + " was not found."); }

    public record OrderState(OrderStatus status, String note) { public OrderState(OrderStatus status) { this(status, null); } }
    public record ReturnState(String status, String note) { public ReturnState(String status) { this(status, null); } }
}