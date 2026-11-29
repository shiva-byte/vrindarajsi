package in.vrindarajsi.store.modules.orders;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "shipments")
public class Shipment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CommerceOrder order;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_reference", length = 160)
    private String providerReference;

    @Column(name = "provider_shipment_id", length = 160)
    private String providerShipmentId;

    @Column(name = "tracking_number", length = 160)
    private String trackingNumber;

    @Column(nullable = false, length = 32)
    private String status = "PENDING";

    @Column(name = "pickup_status", nullable = false, length = 24)
    private String pickupStatus = "NOT_SCHEDULED";

    @Column(name = "pickup_scheduled_at")
    private Instant pickupScheduledAt;

    @Column(name = "label_url", length = 2000)
    private String labelUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tracking_events", nullable = false, columnDefinition = "jsonb")
    private String trackingEvents = "[]";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Shipment() { }

    public Shipment(CommerceOrder order, String provider) { this.order = order; this.provider = provider; }
    public Shipment(CommerceOrder order, String provider, String providerReference) { this.order = order; this.provider = provider; this.providerReference = providerReference; }
    public UUID getId() { return id; }
    public CommerceOrder getOrder() { return order; }
    public String getProvider() { return provider; }
    public String getProviderReference() { return providerReference; }
    public String getProviderShipmentId() { return providerShipmentId; }
    public String getStatus() { return status; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getTrackingEvents() { return trackingEvents; }
    public String getPickupStatus() { return pickupStatus; }
    public Instant getPickupScheduledAt() { return pickupScheduledAt; }
    public String getLabelUrl() { return labelUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public void markCreating() { this.status = "CREATING"; this.updatedAt = Instant.now(); }
    public void markUnknownIfCreating() { if ("CREATING".equals(status)) { this.status = "UNKNOWN"; this.updatedAt = Instant.now(); } }
    public void markCreated(String shiprocketOrderId, String providerShipmentId, String awb, String courierName) {
        this.providerReference = shiprocketOrderId;
        this.providerShipmentId = providerShipmentId;
        this.trackingNumber = awb;
        if ("CREATING".equals(status)) this.status = "AWB_ASSIGNED";
        this.updatedAt = Instant.now();
    }
    public void markPickupRequested() { this.pickupStatus = "REQUESTED"; this.updatedAt = Instant.now(); }
    public void markPickupUnknown() { if ("REQUESTED".equals(pickupStatus)) { this.pickupStatus = "UNKNOWN"; this.updatedAt = Instant.now(); } }
    public void markPickupScheduled(Instant scheduledAt) { this.pickupStatus = "SCHEDULED"; this.pickupScheduledAt = scheduledAt; this.updatedAt = Instant.now(); }
    public void updateLabelUrl(String labelUrl) { this.labelUrl = labelUrl; this.updatedAt = Instant.now(); }
    public void updateTracking(String trackingNumber, String status, String trackingEvents) {
        if (trackingNumber != null && !trackingNumber.isBlank()) this.trackingNumber = trackingNumber;
        this.status = status;
        this.trackingEvents = trackingEvents;
        this.updatedAt = Instant.now();
    }
}