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
import in.vrindarajsi.store.modules.orders.OrderItemSnapshot;
import java.util.UUID;

@Entity
@Table(name = "return_request_items")
public class ReturnRequestItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_request_id", nullable = false)
    private ReturnRequest returnRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItemSnapshot orderItem;

    @Column(nullable = false)
    private int quantity;

    protected ReturnRequestItem() { }

    public ReturnRequestItem(OrderItemSnapshot orderItem, int quantity) { this.orderItem = orderItem; this.quantity = quantity; }
    public UUID getId() { return id; }
    public OrderItemSnapshot getOrderItem() { return orderItem; }
    public int getQuantity() { return quantity; }
    public void setReturnRequest(ReturnRequest returnRequest) { this.returnRequest = returnRequest; }
}