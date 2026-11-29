package in.vrindarajsi.store.modules.orders;

import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutSettingsRequest;
import in.vrindarajsi.store.modules.orders.OrderDtos.CheckoutSettingsView;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoreSettingsService {
    private final StoreSettingsRepository settings;
    private final AppUserRepository users;
    private final AuditEventService audit;

    public StoreSettingsService(StoreSettingsRepository settings, AppUserRepository users, AuditEventService audit) {
        this.settings = settings;
        this.users = users;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public CheckoutSettingsView get() {
        return settings.getSettings().map(this::view).orElse(new CheckoutSettingsView(null, null, null, null, null, false));
    }

    @Transactional
    public CheckoutSettingsView update(String actorEmail, String ipAddress, CheckoutSettingsRequest request) {
        AppUser actor = users.findByEmailIgnoreCase(actorEmail).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        StoreSettings current = settings.getSettings().orElseGet(StoreSettings::empty);
        if (request.checkoutEnabled() && (request.taxRateBasisPoints() == null || request.pricesIncludeTax() == null || request.flatShippingMinor() == null || request.returnWindowDays() == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Checkout requires approved tax, shipping, currency, and return-window values.");
        }
        CheckoutSettingsView previous = view(current);
        current.update(request.currency(), request.taxRateBasisPoints(), request.pricesIncludeTax(), request.flatShippingMinor(), request.returnWindowDays(), request.checkoutEnabled(), actor);
        StoreSettings saved = settings.save(current);
        CheckoutSettingsView next = view(saved);
        audit.record(actorEmail, "STORE_SETTINGS_UPDATED", "StoreSettings", "1", ipAddress, previous, next);
        return next;
    }

    public CheckoutSettingsView view(StoreSettings settings) {
        return new CheckoutSettingsView(settings.getCurrency(), settings.getTaxRateBasisPoints(), settings.getPricesIncludeTax(), settings.getFlatShippingMinor(), settings.getReturnWindowDays(), settings.isCheckoutEnabled());
    }
}