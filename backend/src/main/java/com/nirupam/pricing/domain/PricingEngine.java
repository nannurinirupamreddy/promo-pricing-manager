package com.nirupam.pricing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Works out what a product costs a customer on a given day.
 *
 * <ol>
 *   <li>Only promotions active on that day count (start and end dates are inclusive).</li>
 *   <li>If several are active, the customer gets the one with the lowest price.</li>
 *   <li>A promotion may never push margin (as a share of the selling price) below
 *       {@code minMarginPercent}. If it would, the price stops at that floor.</li>
 * </ol>
 *
 * Money is BigDecimal throughout and rounded to cents (half up) only at the end.
 * This class has no framework dependencies so the rules can be unit tested on their own.
 */
public final class PricingEngine {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal minMarginPercent;

    public PricingEngine(BigDecimal minMarginPercent) {
        if (minMarginPercent.signum() < 0 || minMarginPercent.compareTo(HUNDRED) >= 0) {
            throw new IllegalArgumentException("minimum margin must be between 0 and 100");
        }
        this.minMarginPercent = minMarginPercent;
    }

    public BigDecimal minMarginPercent() {
        return minMarginPercent;
    }

    /**
     * The lowest price a promotion may set for a product with this cost: the price at which
     * margin on the selling price is exactly the minimum, rounded up to the next cent so the
     * margin never ends up a fraction below it.
     */
    public BigDecimal priceFloor(BigDecimal cost) {
        BigDecimal keep = BigDecimal.ONE.subtract(minMarginPercent.divide(HUNDRED));
        return cost.divide(keep, 2, RoundingMode.CEILING);
    }

    public PriceQuote quote(BigDecimal listPrice, BigDecimal cost, List<PromotionRule> promotions, LocalDate date) {
        Optional<PromotionRule> best = promotions.stream()
                .filter(p -> p.isActiveOn(date))
                .min(Comparator.comparing(p -> p.apply(listPrice)));

        BigDecimal list = listPrice.setScale(2, RoundingMode.HALF_UP);
        if (best.isEmpty()) {
            return new PriceQuote(list, list, zero(), null, margin(list, cost), false);
        }

        BigDecimal discounted = best.get().apply(listPrice).setScale(2, RoundingMode.HALF_UP);
        // The floor only limits discounts; it never raises a price above the list price.
        BigDecimal floor = priceFloor(cost).min(list);
        boolean floorApplied = discounted.compareTo(floor) < 0;
        BigDecimal finalPrice = floorApplied ? floor : discounted;

        return new PriceQuote(list, finalPrice, list.subtract(finalPrice), best.get().name(),
                margin(finalPrice, cost), floorApplied);
    }

    /** Margin as a percentage of the selling price: (price - cost) / price. */
    private static BigDecimal margin(BigDecimal price, BigDecimal cost) {
        if (price.signum() == 0) {
            return zero();
        }
        return price.subtract(cost).multiply(HUNDRED).divide(price, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }
}
