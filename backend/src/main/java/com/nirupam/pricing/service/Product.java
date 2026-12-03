package com.nirupam.pricing.service;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;

@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(nullable = false)
    private String name;

    /** What the product costs the business. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cost;

    /** The everyday price before any promotion. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal listPrice;

    protected Product() {
    }

    public Product(String sku, String name, BigDecimal cost, BigDecimal listPrice) {
        this.sku = sku;
        this.name = name;
        this.cost = cost;
        this.listPrice = listPrice;
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public BigDecimal getListPrice() {
        return listPrice;
    }
}
