package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.catalog.ProductVariant;
import in.vrindarajsi.store.modules.catalog.ProductVariantRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {
    private final ProductVariantRepository variants;
    private final InventoryAdjustmentRepository adjustments;
    private final AppUserRepository users;
    private final AuditEventService audit;

    public InventoryService(ProductVariantRepository variants, InventoryAdjustmentRepository adjustments, AppUserRepository users, AuditEventService audit) {
        this.variants = variants;
        this.adjustments = adjustments;
        this.users = users;
        this.audit = audit;
    }

    @Transactional
    public ProductVariant adjust(UUID variantId, String actorEmail, int delta, String reason, String ipAddress) {
        if (delta == 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Inventory adjustment cannot be zero.");
        ProductVariant variant = variants.findByIdForUpdate(variantId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Variant was not found."));
        int previous = variant.getStockQuantity();
        if (previous + delta < variant.getReservedQuantity()) throw new ApiException(HttpStatus.CONFLICT, "Stock cannot be lower than reserved quantity.");
        variant.adjustStock(delta);
        AppUser actor = users.findByEmailIgnoreCase(actorEmail).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        adjustments.save(new InventoryAdjustment(variant, actor, delta, reason.trim()));
        audit.record(actorEmail, "INVENTORY_ADJUSTED", "ProductVariant", variantId.toString(), ipAddress, new StockState(previous), new StockState(variant.getStockQuantity()));
        return variant;
    }

    public record StockState(int availableQuantity) { }
}