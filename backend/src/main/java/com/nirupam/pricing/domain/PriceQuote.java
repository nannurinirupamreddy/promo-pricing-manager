package com.nirupam.pricing.domain;

import java.math.BigDecimal;

/**
 * The price a customer pays on a given day, and why.
 *
 * @param appliedPromotion name of the promotion used, or null if none was active
 * @param floorApplied     true when the promotion would have pushed the price below the
 *                         minimum margin, so the price was raised to the floor instead
 */
public record PriceQuote(
        BigDecimal listPrice,
        BigDecimal finalPrice,
        BigDecimal discount,
        String appliedPromotion,
        BigDecimal marginPercent,
        boolean floorApplied) {
}
