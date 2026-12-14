package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Модуль расчёта цены заказа. Намеренно почти не покрыт тестами и
 * содержит magic numbers / нечитаемые ветвления скидок - цель для
 * характеризационных тестов (ЛР2) и mutation-testing гейта PIT (ЛР5).
 */
@Component
public class PricingCalculator {

    private static final int BULK_DISCOUNT_QUANTITY = 10;
    private static final BigDecimal BULK_DISCOUNT_RATE = new BigDecimal("0.95");
    private static final BigDecimal VIP_DISCOUNT_RATE = new BigDecimal("0.90");
    private static final BigDecimal WHOLESALE_DISCOUNT_RATE = new BigDecimal("0.85");
    private static final BigDecimal PERCENT_COUPON_RATE = new BigDecimal("0.80");
    private static final BigDecimal LARGE_ORDER_THRESHOLD = new BigDecimal("1000");
    private static final BigDecimal LARGE_ORDER_DISCOUNT_RATE = new BigDecimal("0.98");
    private static final BigDecimal FIXED_COUPON_DISCOUNT = BigDecimal.TEN;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final String VIP = "vip";
    private static final String WHOLESALE = "wholesale";
    private static final String FIXED_COUPON = "SAVE10";
    private static final String PERCENT_COUPON = "SAVE20PERCENT";

    public record LineItem(BigDecimal price, int quantity) {
    }

    public BigDecimal calculateOrderTotal(List<LineItem> items, String customerType, String couponCode) {
        BigDecimal total = BigDecimal.ZERO;

        for (LineItem item : items) {
            BigDecimal linePrice = item.price().multiply(BigDecimal.valueOf(item.quantity()));
            if (item.quantity() > BULK_DISCOUNT_QUANTITY) {
                linePrice = linePrice.multiply(BULK_DISCOUNT_RATE);
            }
            total = total.add(linePrice);
        }

        if (VIP.equals(customerType)) {
            total = total.multiply(VIP_DISCOUNT_RATE);
        } else if (WHOLESALE.equals(customerType)) {
            total = total.multiply(WHOLESALE_DISCOUNT_RATE);
        }

        if (FIXED_COUPON.equals(couponCode)) {
            total = total.subtract(FIXED_COUPON_DISCOUNT);
        } else if (PERCENT_COUPON.equals(couponCode)) {
            total = total.multiply(PERCENT_COUPON_RATE);
        }

        if (total.compareTo(ZERO) < 0) {
            total = ZERO;
        }

        if (total.compareTo(LARGE_ORDER_THRESHOLD) > 0) {
            total = total.multiply(LARGE_ORDER_DISCOUNT_RATE);
        }

        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
