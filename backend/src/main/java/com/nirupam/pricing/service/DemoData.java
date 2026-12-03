package com.nirupam.pricing.service;

import com.nirupam.pricing.domain.DiscountType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Loads a small catalog on startup so the UI has something to show. Turned off in tests. */
@Component
@ConditionalOnProperty(name = "pricing.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoData implements ApplicationRunner {

    private final ProductRepository products;
    private final PromotionRepository promotions;

    public DemoData(ProductRepository products, PromotionRepository promotions) {
        this.products = products;
        this.promotions = promotions;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (products.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        Product coffee = products.save(new Product("COF-001", "Ground Coffee 12 oz", new BigDecimal("4.20"), new BigDecimal("8.99")));
        Product oats = products.save(new Product("OAT-002", "Rolled Oats 42 oz", new BigDecimal("2.10"), new BigDecimal("4.49")));
        Product soap = products.save(new Product("SOP-003", "Dish Soap 24 oz", new BigDecimal("1.60"), new BigDecimal("3.29")));
        products.save(new Product("PAP-004", "Paper Towels 6 rolls", new BigDecimal("5.75"), new BigDecimal("9.99")));
        products.save(new Product("RCE-005", "Jasmine Rice 5 lb", new BigDecimal("3.40"), new BigDecimal("6.79")));

        promotions.save(new Promotion(coffee, "Weekend 20% off", DiscountType.PERCENT_OFF, new BigDecimal("20"),
                today.minusDays(1), today.plusDays(2)));
        promotions.save(new Promotion(coffee, "$1 off coffee", DiscountType.AMOUNT_OFF, new BigDecimal("1.00"),
                today.minusDays(7), today.plusDays(7)));
        promotions.save(new Promotion(oats, "Clearance 60% off", DiscountType.PERCENT_OFF, new BigDecimal("60"),
                today, today.plusDays(14)));
        promotions.save(new Promotion(soap, "Next month 10% off", DiscountType.PERCENT_OFF, new BigDecimal("10"),
                today.plusDays(30), today.plusDays(60)));
    }
}
