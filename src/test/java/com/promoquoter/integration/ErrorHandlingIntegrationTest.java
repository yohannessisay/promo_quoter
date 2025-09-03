package com.promoquoter.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.dto.CartRequest;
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
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests focusing on error handling scenarios and edge cases
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorHandlingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PromotionRepository promotionRepository;

    private Product testProduct;

    @BeforeEach
    @Transactional
    void setUp() {
        // Clean up
        promotionRepository.deleteAll();
        productRepository.deleteAll();

        // Create test product
        testProduct = new Product("Test Product", ProductCategory.ELECTRONICS, new BigDecimal("100.00"), 10);
        testProduct = productRepository.save(testProduct);
    }

    @Test
    @Transactional
    void cartQuote_ProductNotFound_ReturnsNotFound() throws Exception {
        // Given - Cart with non-existent product
        UUID nonExistentId = UUID.randomUUID();
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(nonExistentId, 1)
        ));

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Product not found"))
                .andExpect(jsonPath("$.productId").value(nonExistentId.toString()));
    }

    @Test
    @Transactional
    void cartConfirm_InsufficientStock_ReturnsConflict() throws Exception {
        // Given - Cart requesting more than available stock
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 15) // Only 10 available
        ));

        // When & Then
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Insufficient stock"))
                .andExpect(jsonPath("$.productId").value(testProduct.getId().toString()))
                .andExpect(jsonPath("$.requestedQuantity").value(15))
                .andExpect(jsonPath("$.availableStock").value(10));
    }

    @Test
    @Transactional
    void cartRequest_InvalidData_ReturnsBadRequest() throws Exception {
        // Given - Invalid cart request JSON
        String invalidJson = """
            {
                "items": [
                    {
                        "productId": "%s",
                        "qty": -1
                    }
                ]
            }
            """.formatted(testProduct.getId());

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0]").value("Quantity must be positive"));
    }

    @Test
    @Transactional
    void cartRequest_NullProductId_ReturnsBadRequest() throws Exception {
        // Given - Cart request with null product ID
        String invalidJson = """
            {
                "items": [
                    {
                        "productId": null,
                        "qty": 1
                    }
                ]
            }
            """;

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0]").value("Product ID cannot be null"));
    }

    @Test
    @Transactional
    void cartRequest_EmptyItems_ReturnsBadRequest() throws Exception {
        // Given - Cart request with empty items list
        String invalidJson = """
            {
                "items": []
            }
            """;

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0]").value("Items list cannot be empty"));
    }

    @Test
    @Transactional
    void cartRequest_NullItems_ReturnsBadRequest() throws Exception {
        // Given - Cart request with null items
        String invalidJson = """
            {
                "items": null
            }
            """;

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0]").value("Items list cannot be null"));
    }

    @Test
    @Transactional
    void cartConfirm_MissingIdempotencyKey_ReturnsBadRequest() throws Exception {
        // Given - Valid cart request but missing idempotency key
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 1)
        ));

        // When & Then
        mockMvc.perform(post("/cart/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Idempotency-Key header is required"));
    }

    @Test
    @Transactional
    void cartConfirm_EmptyIdempotencyKey_ReturnsBadRequest() throws Exception {
        // Given - Valid cart request but empty idempotency key
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 1)
        ));

        // When & Then
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", "")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Idempotency-Key header cannot be empty"));
    }

    @Test
    @Transactional
    void cartRequest_InvalidProductIdFormat_ReturnsBadRequest() throws Exception {
        // Given - Cart request with invalid UUID format
        String invalidJson = """
            {
                "items": [
                    {
                        "productId": "not-a-valid-uuid",
                        "qty": 1
                    }
                ]
            }
            """;

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void cartRequest_ZeroQuantity_ReturnsBadRequest() throws Exception {
        // Given - Cart request with zero quantity
        String invalidJson = """
            {
                "items": [
                    {
                        "productId": "%s",
                        "qty": 0
                    }
                ]
            }
            """.formatted(testProduct.getId());

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0]").value("Quantity must be positive"));
    }

    @Test
    @Transactional
    void cartRequest_MalformedJson_ReturnsBadRequest() throws Exception {
        // Given - Malformed JSON
        String malformedJson = """
            {
                "items": [
                    {
                        "productId": "%s",
                        "qty": 1
                    }
                // Missing closing bracket
            """.formatted(testProduct.getId());

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(malformedJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void cartQuote_MultipleProductsOneNotFound_ReturnsNotFound() throws Exception {
        // Given - Cart with mix of valid and invalid products
        UUID nonExistentId = UUID.randomUUID();
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 1),
            new CartRequest.CartItem(nonExistentId, 2)
        ));

        // When & Then
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Product not found"))
                .andExpect(jsonPath("$.productId").value(nonExistentId.toString()));
    }

    @Test
    @Transactional
    void cartConfirm_PartialStockFailure_NoReservation() throws Exception {
        // Given - Multiple products, one with insufficient stock
        Product lowStockProduct = new Product("Low Stock", ProductCategory.CLOTHING, new BigDecimal("50.00"), 2);
        lowStockProduct = productRepository.save(lowStockProduct);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 5),      // Available: 10
            new CartRequest.CartItem(lowStockProduct.getId(), 5)   // Available: 2 (insufficient)
        ));

        // When & Then
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Insufficient stock"))
                .andExpect(jsonPath("$.productId").value(lowStockProduct.getId().toString()));

        // Verify no stock was reserved for either product
        Product unchangedTestProduct = productRepository.findById(testProduct.getId()).orElseThrow();
        Product unchangedLowStockProduct = productRepository.findById(lowStockProduct.getId()).orElseThrow();
        
        assertEquals(Integer.valueOf(10), unchangedTestProduct.getStock());
        assertEquals(Integer.valueOf(2), unchangedLowStockProduct.getStock());
    }

    @Test
    @Transactional
    void promotionWithExtremeDiscount_PriceFloorEnforced() throws Exception {
        // Given - Promotion with extreme discount that would make price negative
        Promotion extremePromotion = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 200.0), // 200% off
            true,
            1
        );
        promotionRepository.save(extremePromotion);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 1)
        ));

        // When & Then - Should not allow negative prices
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalTotal").value("0.00")) // Price floor at 0
                .andExpect(jsonPath("$.items[0].finalLineTotal").value("0.00"));
    }

    @Test
    @Transactional
    void cartRequest_VeryLargeQuantity_HandledGracefully() throws Exception {
        // Given - Cart request with very large quantity
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), Integer.MAX_VALUE)
        ));

        // When & Then - Should handle gracefully without overflow
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").exists())
                .andExpect(jsonPath("$.finalTotal").exists());
    }

    @Test
    @Transactional
    void cartRequest_DuplicateProductIds_HandledCorrectly() throws Exception {
        // Given - Cart request with duplicate product IDs
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 2),
            new CartRequest.CartItem(testProduct.getId(), 3) // Same product, different quantities
        ));

        // When & Then - Should handle duplicate products correctly
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.subtotal").value("500.00")) // 5 * 100.00
                .andExpect(jsonPath("$.finalTotal").exists());
    }

    @Test
    @Transactional
    void cartConfirm_IdempotencyKeyConflictDifferentData_ReturnsConflict() throws Exception {
        // Given - First successful request
        String idempotencyKey = UUID.randomUUID().toString();
        CartRequest firstRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 1)
        ));

        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(firstRequest)))
                .andExpect(status().isCreated());

        // When - Second request with same key but different data
        CartRequest conflictingRequest = new CartRequest(List.of(
            new CartRequest.CartItem(testProduct.getId(), 2) // Different quantity
        ));

        // Then
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(conflictingRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Idempotency key conflict"))
                .andExpect(jsonPath("$.message").value("Request data differs from original request with same idempotency key"));
    }
}