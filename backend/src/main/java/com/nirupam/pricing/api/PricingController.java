package com.nirupam.pricing.api;

import com.nirupam.pricing.api.Dtos.ProductRequest;
import com.nirupam.pricing.api.Dtos.ProductView;
import com.nirupam.pricing.api.Dtos.PromotionRequest;
import com.nirupam.pricing.api.Dtos.PromotionView;
import com.nirupam.pricing.domain.PriceQuote;
import com.nirupam.pricing.service.PricingService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PricingController {

    private final PricingService service;

    public PricingController(PricingService service) {
        this.service = service;
    }

    /** Every product with the price a customer pays on {@code date} (today if omitted). */
    @GetMapping("/products")
    public List<ProductView> products(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.listProducts(date == null ? LocalDate.now() : date);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView createProduct(@Valid @RequestBody ProductRequest request) {
        return service.createProduct(request);
    }

    @GetMapping("/products/{id}/quote")
    public PriceQuote quote(@PathVariable Long id,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.quote(id, date == null ? LocalDate.now() : date);
    }

    @GetMapping("/promotions")
    public List<PromotionView> promotions() {
        return service.listPromotions();
    }

    @PostMapping("/promotions")
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionView createPromotion(@Valid @RequestBody PromotionRequest request) {
        return service.createPromotion(request);
    }

    @DeleteMapping("/promotions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePromotion(@PathVariable Long id) {
        service.deletePromotion(id);
    }

    /** The pricing rules the UI needs to explain prices, e.g. the minimum margin. */
    @GetMapping("/settings")
    public Map<String, BigDecimal> settings() {
        return Map.of("minMarginPercent", service.minMarginPercent());
    }
}
