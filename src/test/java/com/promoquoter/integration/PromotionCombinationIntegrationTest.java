package com.promoquoter.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.repository.ProductRepository;
import com.promoquoter.repository.PromotionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests focusing on complex promotion rule combinations and edge cases
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PromotionCombinationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PromotionRepository promotionRepository;

    private Product electronicsProduct1;
    private Product electronicsProduct2;
    private Product clothingProduct1;
    private Product clothingProduct2;

    @BeforeEach
    @Transactional
    void setUp() {
        // Clean up
        promotionRepository.deleteAll();
        productRepository.deleteAll();

        // Create test products
        electronicsProduct1 = new Product("Laptop", ProductCategory.ELECTRONICS, new BigDecimal("1000.00"), 20);
        electronicsProduct2 = new Product("Phone", ProductCategory.ELECTRONICS, new BigDecimal("500.00"), 30);
        clothingProduct1 = new Product("Shirt", ProductCategory.CLOTHING, new BigDecimal("30.00"), 50);
        clothingProduct2 = new Product("Pants", ProductCategory.CLOTHING, new BigDecimal("60.00"), 40);

        electronicsProduct1 = productRepository.save(electronicsProduct1);
        electronicsProduct2 = productRepository.save(electronicsProduct2);
        clothingProduct1 = productRepository.save(clothingProduct1);
        clothingProduct2 = productRepository.save(clothingProduct2);
    }

    @Test
    @Transactional
    void multipleCategoryPromotions_DifferentPriorities_AppliedInOrder() throws Exception {
        // Given - Multiple category promotions with different priorities
        Promotion electronicsPromo = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 15.0),
            true,
            1 // Higher priority (applied first)
        );

        Promotion clothingPromo = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "CLOTHING", "discountPercentage", 20.0),
            true,
            2 // Lower priority (applied second)
        );

        promotionRepository.save(electronicsPromo);
        promotionRepository.save(clothingPromo);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct1.getId(), 1), // $1000 - 15% = $850
            new CartRequest.CartItem(clothingProduct1.getId(), 2)     // $60 - 20% = $48
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then
        assertEquals(new BigDecimal("1060.00"), response.getSubtotal()); // 1000 + 60
        assertEquals(new BigDecimal("162.00"), response.getTotalDiscount()); // 150 + 12
        assertEquals(new BigDecimal("898.00"), response.getFinalTotal());
        assertEquals(2, response.getAppliedPromotions().size());
    }

    @Test
    @Transactional
    void multipleBuyXGetYPromotions_SameProduct_StackCorrectly() throws Exception {
        // Given - Multiple BuyXGetY promotions for same product
        Promotion buyTwoGetOne = new Promotion(
            PromotionType.BUY_X_GET_Y,
            Map.of("productId", clothingProduct1.getId().toString(), "buyQuantity", 2, "getQuantity", 1),
            true,
            1
        );

        Promotion buyFourGetTwo = new Promotion(
            PromotionType.BUY_X_GET_Y,
            Map.of("productId", clothingProduct1.getId().toString(), "buyQuantity", 4, "getQuantity", 2),
            true,
            2
        );

        promotionRepository.save(buyTwoGetOne);
        promotionRepository.save(buyFourGetTwo);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(clothingProduct1.getId(), 6) // Should trigger both promotions
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - Should apply the better promotion (buy 4 get 2)
        assertEquals(new BigDecimal("180.00"), response.getSubtotal()); // 6 * 30
        assertEquals(new BigDecimal("60.00"), response.getTotalDiscount()); // 2 * 30 (2 free items)
        assertEquals(new BigDecimal("120.00"), response.getFinalTotal()); // Pay for 4 items
    }

    @Test
    @Transactional
    void categoryAndBuyXGetYCombination_ComplexCart_CalculatedCorrectly() throws Exception {
        // Given - Category promotion and BuyXGetY promotion
        Promotion electronicsDiscount = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 10.0),
            true,
            1
        );

        Promotion clothingBuyXGetY = new Promotion(
            PromotionType.BUY_X_GET_Y,
            Map.of("productId", clothingProduct1.getId().toString(), "buyQuantity", 3, "getQuantity", 1),
            true,
            2
        );

        promotionRepository.save(electronicsDiscount);
        promotionRepository.save(clothingBuyXGetY);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct1.getId(), 1), // $1000 - 10% = $900
            new CartRequest.CartItem(electronicsProduct2.getId(), 2), // $1000 - 10% = $900
            new CartRequest.CartItem(clothingProduct1.getId(), 4),    // $120, buy 3 get 1 = $90
            new CartRequest.CartItem(clothingProduct2.getId(), 1)     // $60, no promotion
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then
        assertEquals(new BigDecimal("2180.00"), response.getSubtotal()); // 1000 + 1000 + 120 + 60
        assertEquals(new BigDecimal("230.00"), response.getTotalDiscount()); // 100 + 100 + 30 + 0
        assertEquals(new BigDecimal("1950.00"), response.getFinalTotal());
        assertEquals(2, response.getAppliedPromotions().size());
    }

    @Test
    @Transactional
    void inactivePromotions_NotApplied() throws Exception {
        // Given - Active and inactive promotions
        Promotion activePromotion = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 15.0),
            true,
            1
        );

        Promotion inactivePromotion = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 50.0),
            false, // Inactive
            0
        );

        promotionRepository.save(activePromotion);
        promotionRepository.save(inactivePromotion);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct1.getId(), 1)
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - Only active promotion should be applied
        assertEquals(new BigDecimal("1000.00"), response.getSubtotal());
        assertEquals(new BigDecimal("150.00"), response.getTotalDiscount()); // 15% not 50%
        assertEquals(new BigDecimal("850.00"), response.getFinalTotal());
        assertEquals(1, response.getAppliedPromotions().size());
    }

    @Test
    @Transactional
    void promotionPriorityOrdering_LowerNumberHigherPriority() throws Exception {
        // Given - Promotions with different priorities
        Promotion highPriorityPromo = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 20.0),
            true,
            1 // Higher priority (lower number)
        );

        Promotion lowPriorityPromo = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 10.0),
            true,
            5 // Lower priority (higher number)
        );

        promotionRepository.save(highPriorityPromo);
        promotionRepository.save(lowPriorityPromo);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct1.getId(), 1)
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - Higher priority promotion should be applied first
        assertEquals(new BigDecimal("1000.00"), response.getSubtotal());
        // First: 20% off = $800, then 10% off $800 = $720
        assertEquals(new BigDecimal("280.00"), response.getTotalDiscount());
        assertEquals(new BigDecimal("720.00"), response.getFinalTotal());
        assertEquals(2, response.getAppliedPromotions().size());
    }

    @Test
    @Transactional
    void buyXGetYWithInsufficientQuantity_PartialApplication() throws Exception {
        // Given - BuyXGetY promotion requiring more items than in cart
        Promotion buyFiveGetTwo = new Promotion(
            PromotionType.BUY_X_GET_Y,
            Map.of("productId", clothingProduct1.getId().toString(), "buyQuantity", 5, "getQuantity", 2),
            true,
            1
        );

        promotionRepository.save(buyFiveGetTwo);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(clothingProduct1.getId(), 3) // Less than required 5
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - No promotion should be applied
        assertEquals(new BigDecimal("90.00"), response.getSubtotal()); // 3 * 30
        assertEquals(new BigDecimal("0.00"), response.getTotalDiscount());
        assertEquals(new BigDecimal("90.00"), response.getFinalTotal());
        assertEquals(0, response.getAppliedPromotions().size());
    }

    @Test
    @Transactional
    void mixedCategoriesWithSelectivePromotions_OnlyApplicablePromotionsApplied() throws Exception {
        // Given - Promotions for specific categories
        Promotion electronicsOnly = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 25.0),
            true,
            1
        );

        Promotion clothingBuyXGetY = new Promotion(
            PromotionType.BUY_X_GET_Y,
            Map.of("productId", clothingProduct1.getId().toString(), "buyQuantity", 2, "getQuantity", 1),
            true,
            2
        );

        promotionRepository.save(electronicsOnly);
        promotionRepository.save(clothingBuyXGetY);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct1.getId(), 1), // Gets 25% off
            new CartRequest.CartItem(clothingProduct1.getId(), 3),    // Gets buy 2 get 1
            new CartRequest.CartItem(clothingProduct2.getId(), 1)     // No promotion
        ));

        // When
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then
        assertEquals(new BigDecimal("1150.00"), response.getSubtotal()); // 1000 + 90 + 60
        assertEquals(new BigDecimal("280.00"), response.getTotalDiscount()); // 250 + 30 + 0
        assertEquals(new BigDecimal("870.00"), response.getFinalTotal());
        assertEquals(2, response.getAppliedPromotions().size());

        // Verify specific line item calculations
        CartResponse.CartLineItem electronicsItem = response.getItems().stream()
            .filter(item -> item.getProductId().equals(electronicsProduct1.getId()))
            .findFirst().orElseThrow();
        assertEquals(new BigDecimal("250.00"), electronicsItem.getDiscountApplied());

        CartResponse.CartLineItem clothingItem1 = response.getItems().stream()
            .filter(item -> item.getProductId().equals(clothingProduct1.getId()))
            .findFirst().orElseThrow();
        assertEquals(new BigDecimal("30.00"), clothingItem1.getDiscountApplied());

        CartResponse.CartLineItem clothingItem2 = response.getItems().stream()
            .filter(item -> item.getProductId().equals(clothingProduct2.getId()))
            .findFirst().orElseThrow();
        assertEquals(new BigDecimal("0.00"), clothingItem2.getDiscountApplied());
    }
}