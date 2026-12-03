package com.nirupam.pricing.service;

/** A request that is well-formed but breaks a pricing rule, e.g. a promotion that ends before it starts. */
public class BusinessRuleException extends RuntimeException {

    private final String field;

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
