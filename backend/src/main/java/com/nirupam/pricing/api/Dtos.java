package com.nirupam.pricing.api;

import com.nirupam.pricing.domain.DiscountType;
import com.nirupam.pricing.domain.PriceQuote;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Request and response shapes for the REST API. */
public final class Dtos {

    private Dtos() {
    }

    public record ProductRequest(
            @NotBlank @Size(max = 32) String sku,
            @NotBlank @Size(max = 120) String name,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal cost,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal listPrice) {
    }

    public record PromotionRequest(
            @NotNull Long productId,
            @NotBlank @Size(max = 80) String name,
            @NotNull DiscountType type,
            @NotNull @Positive @DecimalMax("100000") @Digits(integer = 10, fraction = 2) BigDecimal value,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate) {
    }

    /** A product with the price a customer pays on the requested day. */
    public record ProductView(Long id, String sku, String name, BigDecimal cost, PriceQuote quote) {
    }

    public record PromotionView(Long id, Long productId, String productName, String name, DiscountType type,
                                BigDecimal value, LocalDate startDate, LocalDate endDate) {
    }
}
