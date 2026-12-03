package com.nirupam.pricing.domain;

/** How a promotion lowers the price. */
public enum DiscountType {
    /** value is a percentage, e.g. 15 means 15% off. */
    PERCENT_OFF,
    /** value is a fixed dollar amount off the list price. */
    AMOUNT_OFF
}
