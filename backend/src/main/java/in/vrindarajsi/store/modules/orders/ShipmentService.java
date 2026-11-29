package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutAddress;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ShipmentService {
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final ShipmentRepository shipments;
    private final AppUserRepository users;
    private final ShiprocketGateway shiprocket;
    private final AuditEventService audit;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactions;

    public ShipmentService(OrderRepository orders, OrderItemRepository orderItems, ShipmentRepository shipments,
            AppUserRepository users, ShiprocketGateway shiprocket, AuditEventService audit, ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.shipments = shipments;
        this.users = users;
        this.shiprocket = shiprocket;
        this.audit = audit;
        this.objectMapper = objectMapper;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    public ShipmentDtos.ShipmentView create(UUID orderId, String actorEmail, String ipAddress, ShipmentDtos.CreateRequest request) {
        if (!shiprocket.isConfigured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Shiprocket credentials and pickup location are not configured.");
        ShipmentPlan plan = transactions.execute(status -> prepare(orderId, actorEmail, ipAddress, request));
        if (plan == null) throw new IllegalStateException("Shipment intent transaction returned no result.");
        if (plan.existing() != null) return view(plan.existing());

        ShiprocketGateway.ShipmentResult result;
        try {
            result = shiprocket.createAndAssign(plan.shiprocketOrder());
        } catch (RuntimeException exception) {
            transactions.executeWithoutResult(status -> shipments.findById(plan.shipmentId()).ifPresent(Shipment::markUnknownIfCreating));
            throw exception;
        }

        return transactions.execute(status -> {
            Shipment shipment = shipments.findById(plan.shipmentId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shipment was not found."));
            shipment.markCreated(result.shiprocketOrderId(), result.shipmentId(), result.awb(), result.courierName());
                audit.record(actorEmail, "SHIPMENT_CREATED", "Shipment", shipment.getId().toString(), ipAddress, null,
                    new ShipmentCreatedAuditState(shipment.getOrder().getOrderNumber(), result.shiprocketOrderId(), result.awb(), result.courierName()));
            return view(shipment);
        });
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<ShipmentDtos.ShipmentView> list(UUID orderId) {
        return shipments.findAllByOrderIdOrderByCreatedAtDesc(orderId).stream().map(this::view).toList();
    }

    public ShipmentDtos.ShipmentView schedulePickup(UUID orderId, UUID shipmentId, String actorEmail, String ipAddress) {
        Shipment shipment = transactions.execute(status -> preparePickup(orderId, shipmentId, actorEmail, ipAddress));
        if (shipment == null) throw new IllegalStateException("Pickup intent transaction returned no result.");
        if ("SCHEDULED".equals(shipment.getPickupStatus())) return view(shipment);
        try {
            ShiprocketGateway.PickupResult result = shiprocket.schedulePickup(shipment.getProviderShipmentId());
            return transactions.execute(status -> {
                Shipment current = shipments.findById(shipmentId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shipment was not found."));
                current.markPickupScheduled(java.time.Instant.parse(result.scheduledAt()));
                audit.record(actorEmail, "SHIPMENT_PICKUP_SCHEDULED", "Shipment", shipmentId.toString(), ipAddress, null,
                        new ShipmentPickupAuditState(current.getOrder().getOrderNumber(), result.status()));
                return view(current);
            });
        } catch (RuntimeException exception) {
            transactions.executeWithoutResult(status -> shipments.findById(shipmentId).ifPresent(Shipment::markPickupUnknown));
            throw exception;
        }
    }

    public ShipmentDtos.ShipmentView generateLabel(UUID orderId, UUID shipmentId, String actorEmail, String ipAddress) {
        Shipment shipment = shipments.findById(shipmentId).filter(item -> item.getOrder().getId().equals(orderId) && "SHIPROCKET".equals(item.getProvider()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shipment was not found."));
        if (shipment.getLabelUrl() != null && !shipment.getLabelUrl().isBlank()) return view(shipment);
        if (shipment.getProviderShipmentId() == null || shipment.getTrackingNumber() == null) throw new ApiException(HttpStatus.CONFLICT, "The shipment must have an airway bill before generating a label.");
        String labelUrl = shiprocket.generateLabel(shipment.getProviderShipmentId());
        return transactions.execute(status -> {
            Shipment current = shipments.findById(shipmentId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shipment was not found."));
            current.updateLabelUrl(labelUrl);
            audit.record(actorEmail, "SHIPMENT_LABEL_GENERATED", "Shipment", shipmentId.toString(), ipAddress, null,
                    new ShipmentLabelAuditState(current.getOrder().getOrderNumber(), labelUrl));
            return view(current);
        });
    }

    private Shipment preparePickup(UUID orderId, UUID shipmentId, String actorEmail, String ipAddress) {
        Shipment shipment = shipments.findById(shipmentId).filter(item -> item.getOrder().getId().equals(orderId) && "SHIPROCKET".equals(item.getProvider()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shipment was not found."));
        if ("SCHEDULED".equals(shipment.getPickupStatus())) return shipment;
        if ("REQUESTED".equals(shipment.getPickupStatus()) || "UNKNOWN".equals(shipment.getPickupStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "A pickup request is pending reconciliation; do not schedule another pickup.");
        }
        if (shipment.getProviderShipmentId() == null || shipment.getTrackingNumber() == null) throw new ApiException(HttpStatus.CONFLICT, "The shipment must have an airway bill before scheduling pickup.");
        shipment.markPickupRequested();
        audit.record(actorEmail, "SHIPMENT_PICKUP_REQUESTED", "Shipment", shipmentId.toString(), ipAddress, null,
                new ShipmentPickupAuditState(shipment.getOrder().getOrderNumber(), shipment.getProviderShipmentId()));
        return shipment;
    }

    private ShipmentPlan prepare(UUID orderId, String actorEmail, String ipAddress, ShipmentDtos.CreateRequest request) {
        CommerceOrder order = orders.findByIdForUpdate(orderId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order was not found."));
        if (order.getPaymentStatus() != PaymentStatus.PAID || order.getOrderStatus() != OrderStatus.PROCESSING) {
            throw new ApiException(HttpStatus.CONFLICT, "Shipments can only be created for paid orders in processing.");
        }
        if (!"INR".equals(order.getCurrency())) throw new ApiException(HttpStatus.CONFLICT, "Shiprocket shipment creation currently requires an INR order.");
        Shipment existing = shipments.findFirstByOrderIdAndProvider(order.getId(), "SHIPROCKET").orElse(null);
        if (existing != null) {
            if ("UNKNOWN".equals(existing.getStatus()) || "CREATING".equals(existing.getStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "A Shiprocket request is pending reconciliation; do not create a duplicate shipment.");
            }
            return new ShipmentPlan(existing, null, null);
        }

        CheckoutAddress address = parseAddress(order.getShippingAddress());
        if (!"IN".equals(address.countryCode())) throw new ApiException(HttpStatus.CONFLICT, "Shiprocket shipment creation is configured for domestic India delivery.");
        String[] nameParts = address.fullName().trim().split("\\s+", 2);
        List<ShiprocketGateway.ShipmentLine> lines = orderItems.findAllByOrderId(order.getId()).stream().map(item ->
                new ShiprocketGateway.ShipmentLine(item.getProductNameSnapshot(), item.getSkuSnapshot(), item.getQuantity(),
                        major(item.getUnitPriceMinor()), major(item.getDiscountMinor()).divide(BigDecimal.valueOf(item.getQuantity()), 2, RoundingMode.HALF_UP),
                        major(item.getTaxMinor()).divide(BigDecimal.valueOf(item.getQuantity()), 2, RoundingMode.HALF_UP))).toList();
                ShiprocketGateway.ShipmentOrder shiprocketOrder = new ShiprocketGateway.ShipmentOrder(order.getOrderNumber(),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(LocalDateTime.ofInstant(java.time.Instant.now(), ZoneOffset.UTC)),
                    nameParts[0], nameParts.length > 1 ? nameParts[1] : "", address.addressLine(), address.city(), address.postalCode(),
                address.region(), "India", address.email(), address.phone(), lines, major(order.getSubtotalMinor()), major(order.getDiscountMinor()),
                major(order.getShippingMinor()), request.lengthCm(), request.breadthCm(), request.heightCm(), request.weightKg(), request.courierId());
        Shipment shipment = shipments.save(new Shipment(order, "SHIPROCKET", order.getOrderNumber()));
        shipment.markCreating();
        AppUser actor = users.findByEmailIgnoreCase(actorEmail).filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        audit.record(actorEmail, "SHIPMENT_REQUESTED", "Shipment", shipment.getId().toString(), ipAddress, null,
            new ShipmentRequestAuditState(order.getOrderNumber(), request.courierId(), request.lengthCm(), request.breadthCm(), request.heightCm(), request.weightKg(), actor.getEmail()));
        return new ShipmentPlan(null, shipment.getId(), shiprocketOrder);
    }

    private CheckoutAddress parseAddress(String json) {
        try { return objectMapper.readValue(json, CheckoutAddress.class); }
        catch (JsonProcessingException exception) { throw new ApiException(HttpStatus.CONFLICT, "Order shipping address is invalid."); }
    }

    private BigDecimal major(long minor) { return BigDecimal.valueOf(minor).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP); }
    private ShipmentDtos.ShipmentView view(Shipment shipment) { return new ShipmentDtos.ShipmentView(shipment.getId(), shipment.getOrder().getId(), shipment.getOrder().getOrderNumber(), shipment.getProvider(), shipment.getProviderReference(), shipment.getProviderShipmentId(), shipment.getTrackingNumber(), shipment.getStatus(), shipment.getPickupStatus(), shipment.getPickupScheduledAt(), shipment.getLabelUrl(), shipment.getCreatedAt()); }
    private record ShipmentPlan(Shipment existing, UUID shipmentId, ShiprocketGateway.ShipmentOrder shiprocketOrder) { }
    public record ShipmentCreatedAuditState(String orderNumber, String providerOrderId, String awb, String courierName) { }
    public record ShipmentRequestAuditState(String orderNumber, int courierId, BigDecimal lengthCm, BigDecimal breadthCm, BigDecimal heightCm, BigDecimal weightKg, String actorEmail) { }
    public record ShipmentPickupAuditState(String orderNumber, String providerReference) { }
    public record ShipmentLabelAuditState(String orderNumber, String labelUrl) { }
}