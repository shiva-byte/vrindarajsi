package in.vrindarajsi.store.modules.orders;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ReturnRefundCalculator {
    private ReturnRefundCalculator() { }

    public static long eligibleAmount(ReturnRequestItem returnItem) {
        OrderItemSnapshot item = returnItem.getOrderItem();
        int quantity = returnItem.getQuantity();
        int purchased = item.getQuantity();
        long gross = Math.multiplyExact(item.getUnitPriceMinor(), quantity);
        long discount = prorate(item.getDiscountMinor(), quantity, purchased);
        long tax = prorate(item.getTaxMinor(), quantity, purchased);
        return Math.max(0, Math.addExact(Math.subtractExact(gross, discount), tax));
    }

    private static long prorate(long amount, int quantity, int purchased) {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(quantity)).divide(BigDecimal.valueOf(purchased), 0, RoundingMode.DOWN).longValueExact();
    }
}