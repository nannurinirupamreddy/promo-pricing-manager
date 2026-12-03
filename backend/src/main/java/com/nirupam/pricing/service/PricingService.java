package com.nirupam.pricing.service;

import com.nirupam.pricing.api.Dtos.ProductRequest;
import com.nirupam.pricing.api.Dtos.ProductView;
import com.nirupam.pricing.api.Dtos.PromotionRequest;
import com.nirupam.pricing.api.Dtos.PromotionView;
import com.nirupam.pricing.domain.DiscountType;
import com.nirupam.pricing.domain.PriceQuote;
import com.nirupam.pricing.domain.PricingEngine;
import com.nirupam.pricing.domain.PromotionRule;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules around products and promotions; the price math itself lives in {@link PricingEngine}. */
@Service
@Transactional
public class PricingService {

    private final ProductRepository products;
    private final PromotionRepository promotions;
    private final PricingEngine engine;

    public PricingService(ProductRepository products, PromotionRepository promotions,
                          @Value("${pricing.min-margin-percent:10}") BigDecimal minMarginPercent) {
        this.products = products;
        this.promotions = promotions;
        this.engine = new PricingEngine(minMarginPercent);
    }

    public BigDecimal minMarginPercent() {
        return engine.minMarginPercent();
    }

    @Transactional(readOnly = true)
    public List<ProductView> listProducts(LocalDate date) {
        Map<Long, List<PromotionRule>> rulesByProduct = promotions.findAll().stream()
                .collect(Collectors.groupingBy(p -> p.getProduct().getId(),
                        Collectors.mapping(Promotion::toRule, Collectors.toList())));
        return products.findAll().stream()
                .map(p -> view(p, engine.quote(p.getListPrice(), p.getCost(),
                        rulesByProduct.getOrDefault(p.getId(), List.of()), date)))
                .toList();
    }

    @Transactional(readOnly = true)
    public PriceQuote quote(Long productId, LocalDate date) {
        Product product = findProduct(productId);
        List<PromotionRule> rules = promotions.findByProductId(productId).stream().map(Promotion::toRule).toList();
        return engine.quote(product.getListPrice(), product.getCost(), rules, date);
    }

    public ProductView createProduct(ProductRequest request) {
        if (request.listPrice().compareTo(request.cost()) < 0) {
            throw new BusinessRuleException("listPrice", "list price cannot be below cost");
        }
        String sku = request.sku().trim().toUpperCase();
        if (products.existsBySku(sku)) {
            throw new DuplicateSkuException(sku);
        }
        Product saved = products.save(new Product(sku, request.name().trim(), request.cost(), request.listPrice()));
        return view(saved, engine.quote(saved.getListPrice(), saved.getCost(), List.of(), LocalDate.now()));
    }

    @Transactional(readOnly = true)
    public List<PromotionView> listPromotions() {
        return promotions.findAll().stream().map(PricingService::view).toList();
    }

    public PromotionView createPromotion(PromotionRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("endDate", "end date cannot be before start date");
        }
        if (request.type() == DiscountType.PERCENT_OFF && request.value().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessRuleException("value", "a percentage discount cannot exceed 100");
        }
        Product product = findProduct(request.productId());
        if (request.type() == DiscountType.AMOUNT_OFF && request.value().compareTo(product.getListPrice()) > 0) {
            throw new BusinessRuleException("value", "an amount discount cannot exceed the list price");
        }
        Promotion saved = promotions.save(new Promotion(product, request.name().trim(), request.type(),
                request.value(), request.startDate(), request.endDate()));
        return view(saved);
    }

    public void deletePromotion(Long id) {
        if (!promotions.existsById(id)) {
            throw new NotFoundException("No promotion with id " + id);
        }
        promotions.deleteById(id);
    }

    private Product findProduct(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("No product with id " + id));
    }

    private static ProductView view(Product p, PriceQuote quote) {
        return new ProductView(p.getId(), p.getSku(), p.getName(), p.getCost(), quote);
    }

    private static PromotionView view(Promotion p) {
        return new PromotionView(p.getId(), p.getProduct().getId(), p.getProduct().getName(), p.getName(),
                p.getType(), p.getValue(), p.getStartDate(), p.getEndDate());
    }
}
