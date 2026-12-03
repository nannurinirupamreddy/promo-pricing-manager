package com.nirupam.pricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A promotion as the pricing engine sees it. Start and end dates are both inclusive.
 */
public record PromotionRule(String name, DiscountType type, BigDecimal value, LocalDate startDate, LocalDate endDate) {

    public boolean isActiveOn(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    /** The price after applying only this promotion, before any margin floor. */
    public BigDecimal apply(BigDecimal listPrice) {
        BigDecimal discounted = switch (type) {
            case PERCENT_OFF -> listPrice.subtract(listPrice.multiply(value).divide(BigDecimal.valueOf(100)));
            case AMOUNT_OFF -> listPrice.subtract(value);
        };
        return discounted.max(BigDecimal.ZERO);
    }
}
