package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @Test
    void appliesBulkDiscountAboveTenUnits() {
        assertTotal("136.80", List.of(line("12.00", 12)), "regular", null);
    }

    @Test
    void appliesVipAndWholesaleDiscounts() {
        assertTotal("90.00", List.of(line("100.00", 1)), "vip", null);
        assertTotal("85.00", List.of(line("100.00", 1)), "wholesale", null);
    }

    @Test
    void appliesFixedAndPercentageCoupons() {
        assertTotal("40.00", List.of(line("50.00", 1)), "regular", "SAVE10");
        assertTotal("40.00", List.of(line("50.00", 1)), "regular", "SAVE20PERCENT");
    }

    @Test
    void floorsNegativeTotalsAtZero() {
        assertTotal("0.00", List.of(line("5.00", 1)), "regular", "SAVE10");
    }

    @Test
    void appliesLargeOrderDiscountOnlyAboveThreshold() {
        assertTotal("1000.00", List.of(line("1000.00", 1)), "regular", null);
        assertTotal("1009.40", List.of(line("1030.00", 1)), "regular", null);
    }

    @Test
    void roundsHalfUpToTwoDecimalPlaces() {
        assertTotal("10.01", List.of(line("10.005", 1)), "regular", null);
    }

    @Test
    void acceptsEmptyLineItemsAsZeroAndUnknownValuesAsNoDiscount() {
        assertTotal("0.00", List.of(), "other", "unknown");
        assertTotal("10.00", List.of(line("10.00", 1)), "other", "unknown");
    }

    private static PricingCalculator.LineItem line(String price, int quantity) {
        return new PricingCalculator.LineItem(new BigDecimal(price), quantity);
    }

    private void assertTotal(
            String expected,
            List<PricingCalculator.LineItem> items,
            String customerType,
            String couponCode) {
        assertThat(calculator.calculateOrderTotal(items, customerType, couponCode)).isEqualByComparingTo(expected);
    }
}
