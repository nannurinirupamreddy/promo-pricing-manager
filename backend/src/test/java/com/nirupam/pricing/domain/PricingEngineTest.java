package com.nirupam.pricing.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for the pricing rules, with no Spring context. */
class PricingEngineTest {

    private static final LocalDate DAY = LocalDate.of(2027, 7, 1);
    private final PricingEngine engine = new PricingEngine(new BigDecimal("10"));

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static PromotionRule promo(String name, DiscountType type, String value, LocalDate start, LocalDate end) {
        return new PromotionRule(name, type, d(value), start, end);
    }

    @Test
    void noActivePromotionMeansListPrice() {
        PriceQuote q = engine.quote(d("19.99"), d("8.00"), List.of(), DAY);
        assertEquals(d("19.99"), q.finalPrice());
        assertEquals(d("0.00"), q.discount());
        assertNull(q.appliedPromotion());
        assertEquals(d("59.98"), q.marginPercent());
    }

    @Test
    void percentOffIsApplied() {
        PriceQuote q = engine.quote(d("20.00"), d("8.00"),
                List.of(promo("25% off", DiscountType.PERCENT_OFF, "25", DAY, DAY)), DAY);
        assertEquals(d("15.00"), q.finalPrice());
        assertEquals(d("5.00"), q.discount());
        assertEquals("25% off", q.appliedPromotion());
    }

    @Test
    void amountOffIsApplied() {
        PriceQuote q = engine.quote(d("19.99"), d("8.00"),
                List.of(promo("$5 off", DiscountType.AMOUNT_OFF, "5", DAY, DAY)), DAY);
        assertEquals(d("14.99"), q.finalPrice());
    }

    @Test
    void customerGetsTheBestActivePromotion() {
        PriceQuote q = engine.quote(d("19.99"), d("8.00"), List.of(
                promo("20% off", DiscountType.PERCENT_OFF, "20", DAY, DAY),
                promo("$5 off", DiscountType.AMOUNT_OFF, "5", DAY, DAY)), DAY);
        assertEquals("$5 off", q.appliedPromotion());
        assertEquals(d("14.99"), q.finalPrice());
    }

    @Test
    void expiredAndFuturePromotionsAreIgnored() {
        PriceQuote q = engine.quote(d("10.00"), d("4.00"), List.of(
                promo("expired", DiscountType.PERCENT_OFF, "50", DAY.minusDays(10), DAY.minusDays(1)),
                promo("future", DiscountType.PERCENT_OFF, "50", DAY.plusDays(1), DAY.plusDays(10))), DAY);
        assertNull(q.appliedPromotion());
        assertEquals(d("10.00"), q.finalPrice());
    }

    @Test
    void startAndEndDatesAreInclusive() {
        PromotionRule p = promo("July", DiscountType.PERCENT_OFF, "10", DAY, DAY.plusDays(30));
        assertTrue(p.isActiveOn(DAY));
        assertTrue(p.isActiveOn(DAY.plusDays(30)));
        assertFalse(p.isActiveOn(DAY.plusDays(31)));
    }

    @Test
    void deepDiscountStopsAtTheMarginFloor() {
        PriceQuote q = engine.quote(d("19.99"), d("8.00"),
                List.of(promo("Clearance", DiscountType.PERCENT_OFF, "90", DAY, DAY)), DAY);
        assertTrue(q.floorApplied());
        assertEquals(d("8.89"), q.finalPrice());
        // 10% minimum margin on the selling price, never a fraction below it.
        assertTrue(q.marginPercent().compareTo(d("10")) >= 0);
    }

    @Test
    void floorNeverRaisesPriceAboveList() {
        // List price already below the floor: the promotion cannot push it lower, but the floor
        // must not raise it above list either.
        PriceQuote q = engine.quote(d("8.50"), d("8.00"),
                List.of(promo("10% off", DiscountType.PERCENT_OFF, "10", DAY, DAY)), DAY);
        assertEquals(d("8.50"), q.finalPrice());
    }

    @Test
    void amountOffLargerThanPriceNeverGoesNegative() {
        PricingEngine noMargin = new PricingEngine(BigDecimal.ZERO);
        PriceQuote q = noMargin.quote(d("3.00"), d("0.00"),
                List.of(promo("$10 off", DiscountType.AMOUNT_OFF, "10", DAY, DAY)), DAY);
        assertEquals(d("0.00"), q.finalPrice());
    }

    @Test
    void roundsToCentsHalfUp() {
        PriceQuote q = engine.quote(d("9.99"), d("2.00"),
                List.of(promo("15% off", DiscountType.PERCENT_OFF, "15", DAY, DAY)), DAY);
        // 9.99 * 0.85 = 8.4915 -> 8.49
        assertEquals(d("8.49"), q.finalPrice());
    }

    @Test
    void rejectsImpossibleMinimumMargin() {
        assertThrows(IllegalArgumentException.class, () -> new PricingEngine(new BigDecimal("100")));
        assertThrows(IllegalArgumentException.class, () -> new PricingEngine(new BigDecimal("-1")));
    }
}
