package com.promoquoter.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.dto.CartConfirmResponse;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.repository.IdempotencyKeyRepository;
import com.promoquoter.repository.OrderRepository;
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
import java.util.UUID;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive integration tests for cart workflows including quote, confirm, 
 * promotion combinations, concurrency, and idempotency scenarios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PromotionRepository promotionRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    private Product electronicsProduct;
    private Product clothingProduct;
    private Product booksProduct;
    private Promotion categoryPromotion;
    private Promotion buyXGetYPromotion;

    @BeforeEach
    @Transactional
    void setUp() {
        // Clean up all data
        orderRepository.deleteAll();
        idempotencyKeyRepository.deleteAll();
        promotionRepository.deleteAll();
        productRepository.deleteAll();

        // Create test products
        electronicsProduct = new Product("Gaming Laptop", ProductCategory.ELECTRONICS, new BigDecimal("1000.00"), 50);
        clothingProduct = new Product("T-Shirt", ProductCategory.CLOTHING, new BigDecimal("25.00"), 100);
        booksProduct = new Product("Java Programming Book", ProductCategory.BOOKS, new BigDecimal("50.00"), 30);

        electronicsProduct = productRepository.save(electronicsProduct);
        clothingProduct = productRepository.save(clothingProduct);
        booksProduct = productRepository.save(booksProduct);

        // Create test promotions
        categoryPromotion = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "ELECTRONICS", "discountPercentage", 10.0),
            true,
            1
        );

        buyXGetYPromotion = new Promotion(
            PromotionType.BUY_X_GET_Y,
            Map.of("productId", clothingProduct.getId().toString(), "buyQuantity", 2, "getQuantity", 1),
            true,
            2
        );

        categoryPromotion = promotionRepository.save(categoryPromotion);
        buyXGetYPromotion = promotionRepository.save(buyXGetYPromotion);
    }

    @Test
    @Transactional
    void completeCartWorkflow_QuoteToConfirm_Success() throws Exception {
        // Given - Cart with multiple items
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct.getId(), 2),
            new CartRequest.CartItem(clothingProduct.getId(), 3),
            new CartRequest.CartItem(booksProduct.getId(), 1)
        ));

        // When - Get quote
        MvcResult quoteResult = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse quoteResponse = objectMapper.readValue(
            quoteResult.getResponse().getContentAsString(), CartResponse.class);

        // Then - Verify quote calculations
        assertNotNull(quoteResponse);
        assertEquals(3, quoteResponse.getItems().size());
        
        // Electronics: 2 * $1000 = $2000, 10% off = $1800
        // Clothing: 3 * $25 = $75, buy 2 get 1 free = $50 (2 * $25)
        // Books: 1 * $50 = $50, no promotion
        // Total: $1800 + $50 + $50 = $1900
        assertEquals(new BigDecimal("2125.00"), quoteResponse.getSubtotal()); // 2000 + 75 + 50
        assertEquals(new BigDecimal("225.00"), quoteResponse.getTotalDiscount()); // 200 + 25 + 0
        assertEquals(new BigDecimal("1900.00"), quoteResponse.getFinalTotal());
        assertEquals(2, quoteResponse.getAppliedPromotions().size());

        // When - Confirm cart with idempotency key
        String idempotencyKey = UUID.randomUUID().toString();
        MvcResult confirmResult = mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        CartConfirmResponse confirmResponse = objectMapper.readValue(
            confirmResult.getResponse().getContentAsString(), CartConfirmResponse.class);

        // Then - Verify confirmation
        assertNotNull(confirmResponse);
        assertNotNull(confirmResponse.getOrderId());
        assertEquals(new BigDecimal("1900.00"), confirmResponse.getFinalPrice());
        assertEquals(3, confirmResponse.getReservedItems().size());

        // Verify stock was decremented
        Product updatedElectronics = productRepository.findById(electronicsProduct.getId()).orElseThrow();
        Product updatedClothing = productRepository.findById(clothingProduct.getId()).orElseThrow();
        Product updatedBooks = productRepository.findById(booksProduct.getId()).orElseThrow();

        assertEquals(48, updatedElectronics.getStock()); // 50 - 2
        assertEquals(97, updatedClothing.getStock()); // 100 - 3
        assertEquals(29, updatedBooks.getStock()); // 30 - 1
    }

    @Test
    @Transactional
    void promotionRuleCombinations_CategoryAndBuyXGetY_AppliedInOrder() throws Exception {
        // Given - Cart that triggers both promotions
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct.getId(), 1), // 10% off electronics
            new CartRequest.CartItem(clothingProduct.getId(), 4) // Buy 2 get 1 free (twice)
        ));

        // When - Get quote
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - Verify both promotions applied
        assertEquals(2, response.getAppliedPromotions().size());
        
        // Electronics: $1000 - 10% = $900
        // Clothing: 4 * $25 = $100, but buy 2 get 1 free applies twice: pay for 2 items = $50
        assertEquals(new BigDecimal("1100.00"), response.getSubtotal()); // 1000 + 100
        assertEquals(new BigDecimal("150.00"), response.getTotalDiscount()); // 100 + 50
        assertEquals(new BigDecimal("950.00"), response.getFinalTotal());
    }

    @Test
    void concurrentCartConfirmations_SameProduct_HandledSafely() throws Exception {
        // Given - Product with limited stock
        Product limitedProduct = new Product("Limited Item", ProductCategory.TOYS, new BigDecimal("100.00"), 5);
        limitedProduct = productRepository.save(limitedProduct);

        int numberOfThreads = 10;
        int quantityPerRequest = 1;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        // When - Multiple concurrent confirmation requests
        final UUID limitedProductId = limitedProduct.getId();
        for (int i = 0; i < numberOfThreads; i++) {
            final int requestId = i;
            executor.submit(() -> {
                try {
                    CartRequest cartRequest = new CartRequest(List.of(
                        new CartRequest.CartItem(limitedProductId, quantityPerRequest)
                    ));

                    String idempotencyKey = "concurrent-test-" + requestId;
                    
                    MvcResult result = mockMvc.perform(post("/cart/confirm")
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 201) {
                        successCount.incrementAndGet();
                    } else if (result.getResponse().getStatus() == 409) {
                        conflictCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Expected for some requests due to stock conflicts
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        // Then - With optimistic locking, typically only 1 request succeeds
        assertTrue(successCount.get() > 0, "At least one request should succeed");
        assertTrue(successCount.get() <= 5, "No more than 5 requests should succeed (matching available stock)");
        assertEquals(numberOfThreads, successCount.get() + conflictCount.get(), "All requests should either succeed or conflict");

        // Verify final stock reflects successful reservations
        Product finalProduct = productRepository.findById(limitedProduct.getId()).orElseThrow();
        int expectedFinalStock = 5 - successCount.get();
        assertEquals(expectedFinalStock, finalProduct.getStock(),
                "Final stock should reflect successful reservations: " + successCount.get());
    }

    @Test
    @Transactional
    void idempotencyBehavior_SameKeyDifferentData_ReturnsConflict() throws Exception {
        // Given - Initial cart request
        CartRequest initialRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct.getId(), 1)
        ));

        String idempotencyKey = UUID.randomUUID().toString();

        // When - First request succeeds
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(initialRequest)))
                .andExpect(status().isCreated());

        // When - Second request with same key but different data
        CartRequest differentRequest = new CartRequest(List.of(
            new CartRequest.CartItem(clothingProduct.getId(), 2)
        ));

        // Then - Should return conflict
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(differentRequest)))
                .andExpect(status().isConflict());
    }

    @Test
    @Transactional
    void idempotencyBehavior_SameKeyAndData_ReturnsOriginalResponse() throws Exception {
        // Given - Cart request
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct.getId(), 1)
        ));

        String idempotencyKey = UUID.randomUUID().toString();

        // When - First request
        MvcResult firstResult = mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        CartConfirmResponse firstResponse = objectMapper.readValue(
            firstResult.getResponse().getContentAsString(), CartConfirmResponse.class);

        // When - Second request with same key and data
        MvcResult secondResult = mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        CartConfirmResponse secondResponse = objectMapper.readValue(
            secondResult.getResponse().getContentAsString(), CartConfirmResponse.class);

        // Then - Responses should be identical
        assertEquals(firstResponse.getOrderId(), secondResponse.getOrderId());
        assertEquals(firstResponse.getFinalPrice(), secondResponse.getFinalPrice());

        // Verify stock was only decremented once
        Product updatedProduct = productRepository.findById(electronicsProduct.getId()).orElseThrow();
        assertEquals(49, updatedProduct.getStock()); // 50 - 1 (not 48)
    }

    @Test
    @Transactional
    void errorHandling_InsufficientStock_ReturnsConflict() throws Exception {
        // Given - Cart requesting more than available stock
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(electronicsProduct.getId(), 100) // Only 50 available
        ));

        // When & Then - Should return 409 Conflict
        mockMvc.perform(post("/cart/confirm")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Insufficient stock"))
                .andExpect(jsonPath("$.productId").value(electronicsProduct.getId().toString()))
                .andExpect(jsonPath("$.requestedQuantity").value(100))
                .andExpect(jsonPath("$.availableStock").value(50));

        // Verify stock unchanged
        Product unchangedProduct = productRepository.findById(electronicsProduct.getId()).orElseThrow();
        assertEquals(50, unchangedProduct.getStock());
    }

    @Test
    @Transactional
    void errorHandling_ProductNotFound_ReturnsBadRequest() throws Exception {
        // Given - Cart with non-existent product
        UUID nonExistentId = UUID.randomUUID();
        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(nonExistentId, 1)
        ));

        // When & Then - Should return 404 Not Found
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Product not found"))
                .andExpect(jsonPath("$.productId").value(nonExistentId.toString()));
    }

    @Test
    @Transactional
    void errorHandling_InvalidCartData_ReturnsBadRequest() throws Exception {
        // Given - Invalid cart request (negative quantity)
        String invalidJson = """
            {
                "items": [
                    {
                        "productId": "%s",
                        "qty": -1
                    }
                ]
            }
            """.formatted(electronicsProduct.getId());

        // When & Then - Should return 400 Bad Request
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    @Transactional
    void promotionEdgeCases_NegativePricesPrevented() throws Exception {
        // Given - Promotion with very high discount
        Promotion highDiscountPromotion = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "BOOKS", "discountPercentage", 150.0), // 150% off
            true,
            1
        );
        promotionRepository.save(highDiscountPromotion);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(booksProduct.getId(), 1)
        ));

        // When - Get quote
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - Price should not go negative
        assertTrue(response.getFinalTotal().compareTo(BigDecimal.ZERO) >= 0);
        response.getItems().forEach(item -> 
            assertTrue(item.getFinalLineTotal().compareTo(BigDecimal.ZERO) >= 0));
    }

    @Test
    @Transactional
    void roundingBehavior_CurrencyPrecision_HalfUpRounding() throws Exception {
        // Given - Product with price that will create rounding scenarios
        Product roundingProduct = new Product("Rounding Test", ProductCategory.OTHER, new BigDecimal("33.33"), 10);
        roundingProduct = productRepository.save(roundingProduct);

        // Create 10% off promotion
        Promotion roundingPromotion = new Promotion(
            PromotionType.PERCENT_OFF_CATEGORY,
            Map.of("category", "OTHER", "discountPercentage", 10.0),
            true,
            1
        );
        promotionRepository.save(roundingPromotion);

        CartRequest cartRequest = new CartRequest(List.of(
            new CartRequest.CartItem(roundingProduct.getId(), 3)
        ));

        // When - Get quote
        MvcResult result = mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cartRequest)))
                .andExpect(status().isOk())
                .andReturn();

        CartResponse response = objectMapper.readValue(
            result.getResponse().getContentAsString(), CartResponse.class);

        // Then - Verify proper rounding (HALF_UP to 2 decimal places)
        // 3 * 33.33 = 99.99, 10% off = 9.999 -> rounds to 10.00
        // Final: 99.99 - 10.00 = 89.99
        assertEquals(new BigDecimal("99.99"), response.getSubtotal());
        assertEquals(new BigDecimal("10.00"), response.getTotalDiscount());
        assertEquals(new BigDecimal("89.99"), response.getFinalTotal());
    }
}