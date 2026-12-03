package com.nirupam.pricing.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nirupam.pricing.service.ProductRepository;
import com.nirupam.pricing.service.PromotionRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Integration tests: real Spring context, real H2 database, HTTP through MockMvc. */
@SpringBootTest(properties = "pricing.demo-data=false")
@AutoConfigureMockMvc
class PricingApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    ProductRepository products;
    @Autowired
    PromotionRepository promotions;

    @BeforeEach
    void clean() {
        promotions.deleteAll();
        products.deleteAll();
    }

    private long createProduct(String sku, String cost, String listPrice) throws Exception {
        String body = """
                {"sku":"%s","name":"Test %s","cost":%s,"listPrice":%s}""".formatted(sku, sku, cost, listPrice);
        String res = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private String promotion(long productId, String type, String value, LocalDate start, LocalDate end) {
        return """
                {"productId":%d,"name":"Promo","type":"%s","value":%s,"startDate":"%s","endDate":"%s"}"""
                .formatted(productId, type, value, start, end);
    }

    @Test
    void createsProductAndQuotesListPrice() throws Exception {
        long id = createProduct("abc-1", "4.00", "10.00");
        mvc.perform(get("/api/products/{id}/quote", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalPrice").value(10.00))
                .andExpect(jsonPath("$.marginPercent").value(60.00));
    }

    @Test
    void skuIsNormalizedAndMustBeUnique() throws Exception {
        createProduct("abc-1", "4.00", "10.00");
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"ABC-1\",\"name\":\"Dup\",\"cost\":1,\"listPrice\":2}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.sku").exists());
    }

    @Test
    void rejectsInvalidProductWithFieldErrors() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"\",\"name\":\"X\",\"cost\":-1,\"listPrice\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.cost").exists());
    }

    @Test
    void rejectsListPriceBelowCost() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"LOW-1\",\"name\":\"X\",\"cost\":5,\"listPrice\":4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.listPrice").exists());
    }

    @Test
    void activePromotionLowersTheQuote() throws Exception {
        long id = createProduct("PRM-1", "4.00", "10.00");
        LocalDate today = LocalDate.now();
        mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(id, "PERCENT_OFF", "20", today, today.plusDays(3))))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/products/{id}/quote", id))
                .andExpect(jsonPath("$.finalPrice").value(8.00))
                .andExpect(jsonPath("$.appliedPromotion").value("Promo"));
        // The same product on a date after the promotion ends is back at list price.
        mvc.perform(get("/api/products/{id}/quote", id).param("date", today.plusDays(4).toString()))
                .andExpect(jsonPath("$.finalPrice").value(10.00));
    }

    @Test
    void productListShowsMarginFloorWhenPromotionIsTooDeep() throws Exception {
        long id = createProduct("FLR-1", "8.00", "19.99");
        LocalDate today = LocalDate.now();
        mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(id, "PERCENT_OFF", "90", today, today)))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/products"))
                .andExpect(jsonPath("$[0].quote.finalPrice").value(8.89))
                .andExpect(jsonPath("$[0].quote.floorApplied").value(true));
    }

    @Test
    void rejectsPromotionEndingBeforeItStarts() throws Exception {
        long id = createProduct("DAT-1", "4.00", "10.00");
        LocalDate today = LocalDate.now();
        mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(id, "PERCENT_OFF", "10", today, today.minusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.endDate").exists());
    }

    @Test
    void rejectsPercentOverHundredAndAmountOverListPrice() throws Exception {
        long id = createProduct("VAL-1", "4.00", "10.00");
        LocalDate today = LocalDate.now();
        mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(id, "PERCENT_OFF", "120", today, today)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(id, "AMOUNT_OFF", "11", today, today)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownProductReturns404() throws Exception {
        mvc.perform(get("/api/products/{id}/quote", 999_999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(999_999, "PERCENT_OFF", "10", LocalDate.now(), LocalDate.now())))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletesPromotion() throws Exception {
        long id = createProduct("DEL-1", "4.00", "10.00");
        String res = mvc.perform(post("/api/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content(promotion(id, "AMOUNT_OFF", "1", LocalDate.now(), LocalDate.now())))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = json.readTree(res);
        mvc.perform(delete("/api/promotions/{id}", created.get("id").asLong())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/promotions/{id}", created.get("id").asLong())).andExpect(status().isNotFound());
    }

    @Test
    void settingsExposeMinimumMargin() throws Exception {
        mvc.perform(get("/api/settings")).andExpect(jsonPath("$.minMarginPercent").value(10));
    }
}
