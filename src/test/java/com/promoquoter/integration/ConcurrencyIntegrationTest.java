package com.promoquoter.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.dto.CartConfirmResponse;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.repository.OrderRepository;
import com.promoquoter.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;


import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Integration tests focusing on concurrency scenarios and race conditions
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    private Product limitedStockProduct;
    private Product highStockProduct;

    @BeforeEach
    void setUp() {
        // Clean up
        orderRepository.deleteAll();
        productRepository.deleteAll();

        // Create test products
        limitedStockProduct = new Product("Limited Stock Item", ProductCategory.ELECTRONICS, new BigDecimal("100.00"),
                5);
        highStockProduct = new Product("High Stock Item", ProductCategory.CLOTHING, new BigDecimal("50.00"), 1000);

        limitedStockProduct = productRepository.save(limitedStockProduct);
        highStockProduct = productRepository.save(highStockProduct);
    }

    @Test
    void concurrentCartConfirmations_LimitedStock_OnlyAllowedQuantitySucceeds() throws Exception {
        // Given - Multiple threads trying to confirm carts for limited stock product
        int numberOfThreads = 10;
        int quantityPerRequest = 1;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        AtomicInteger otherErrorCount = new AtomicInteger(0);

        List<Future<Void>> futures = new ArrayList<>();

        // When - Submit concurrent requests
        for (int i = 0; i < numberOfThreads; i++) {
            final int requestId = i;
            Future<Void> future = executor.submit(() -> {
                try {
                    startLatch.await(); // Wait for all threads to be ready

                    CartRequest cartRequest = new CartRequest(List.of(
                            new CartRequest.CartItem(limitedStockProduct.getId(),
                                    Integer.valueOf(quantityPerRequest))));

                    String idempotencyKey = "concurrent-test-" + requestId;

                    MvcResult result = mockMvc.perform(post("/cart/confirm")
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    int status = result.getResponse().getStatus();
                    if (status == 201) {
                        successCount.incrementAndGet();
                    } else if (status == 409) {
                        conflictCount.incrementAndGet();
                    } else {
                        otherErrorCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    otherErrorCount.incrementAndGet();
                } finally {
                    completionLatch.countDown();
                }
                return null;
            });
            futures.add(future);
        }

        // Start all threads simultaneously
        startLatch.countDown();

        // Wait for completion
        boolean completed = completionLatch.await(30, TimeUnit.SECONDS);
        assertTrue(completed, "All threads should complete within timeout");

        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        // Then - Verify results with optimistic locking behavior
        // With optimistic locking, typically only 1 request succeeds due to version conflicts
        assertTrue(successCount.get() > 0, "Should have at least one successful confirmation");
        assertTrue(successCount.get() <= 5, "Should not exceed available stock");
        assertEquals(numberOfThreads, successCount.get() + conflictCount.get() + otherErrorCount.get(),
                "All requests should be accounted for");

        // Verify final stock reflects successful reservations
        Product finalProduct = productRepository.findById(limitedStockProduct.getId()).orElseThrow();
        int expectedFinalStock = 5 - successCount.get();
        assertEquals(expectedFinalStock, finalProduct.getStock(), 
                "Final stock should reflect successful reservations: " + successCount.get());
    }

    @Test
    void concurrentCartConfirmations_HighStock_OptimisticLockingBehavior() throws Exception {
        // Given - Multiple threads trying to confirm carts for high stock product
        int numberOfThreads = 5;
        int quantityPerRequest = 10;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<UUID> orderIds = new CopyOnWriteArrayList<>();

        // When - Submit concurrent requests
        for (int i = 0; i < numberOfThreads; i++) {
            final int requestId = i;
            executor.submit(() -> {
                try {
                    startLatch.await();

                    CartRequest cartRequest = new CartRequest(List.of(
                            new CartRequest.CartItem(highStockProduct.getId(), Integer.valueOf(quantityPerRequest))));

                    String idempotencyKey = "high-stock-test-" + requestId;

                    MvcResult result = mockMvc.perform(post("/cart/confirm")
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 201) {
                        successCount.incrementAndGet();
                        CartConfirmResponse response = objectMapper.readValue(
                                result.getResponse().getContentAsString(), CartConfirmResponse.class);
                        orderIds.add(response.getOrderId());
                    } else if (result.getResponse().getStatus() == 409) {
                        conflictCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Expected for concurrent requests with optimistic locking
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - With optimistic locking, typically only 1 request succeeds
        assertTrue(successCount.get() > 0, "At least one request should succeed");
        assertTrue(successCount.get() <= numberOfThreads, "Success count should not exceed thread count");
        assertEquals(successCount.get(), orderIds.size(), "Should have order IDs for successful requests");

        // Verify all order IDs are unique
        assertEquals(orderIds.size(), orderIds.stream().distinct().count(), "All order IDs should be unique");

        // Verify final stock reflects actual successful reservations
        Product finalProduct = productRepository.findById(highStockProduct.getId()).orElseThrow();
        int expectedFinalStock = 1000 - (successCount.get() * quantityPerRequest);
        assertEquals(expectedFinalStock, finalProduct.getStock().intValue(),
                "Final stock should reflect successful reservations: " + successCount.get());
    }

    @Test
    void concurrentIdempotentRequests_SameKey_OnlyOneSucceeds() throws Exception {
        // Given - Multiple threads using same idempotency key
        int numberOfThreads = 5;
        String sharedIdempotencyKey = UUID.randomUUID().toString();
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger duplicateCount = new AtomicInteger(0);
        List<UUID> orderIds = new CopyOnWriteArrayList<>();

        CartRequest cartRequest = new CartRequest(List.of(
                new CartRequest.CartItem(highStockProduct.getId(), Integer.valueOf(1))));

        // When - Submit concurrent requests with same idempotency key
        for (int i = 0; i < numberOfThreads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();

                    MvcResult result = mockMvc.perform(post("/cart/confirm")
                            .header("Idempotency-Key", sharedIdempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 201) {
                        CartConfirmResponse response = objectMapper.readValue(
                                result.getResponse().getContentAsString(), CartConfirmResponse.class);
                        orderIds.add(response.getOrderId());

                        if (orderIds.size() == 1) {
                            successCount.incrementAndGet();
                        } else {
                            duplicateCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    // Expected for some concurrent requests
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - Should handle idempotency correctly
        assertTrue(successCount.get() >= 1, "At least one request should succeed");

        // All successful responses should have same order ID (idempotency)
        if (orderIds.size() > 1) {
            UUID firstOrderId = orderIds.get(0);
            orderIds.forEach(orderId -> assertEquals(firstOrderId, orderId, "All responses should have same order ID"));
        }

        // Verify stock was only decremented once
        Product finalProduct = productRepository.findById(highStockProduct.getId()).orElseThrow();
        assertEquals(999, finalProduct.getStock().intValue(), "Stock should only be decremented once");
    }

    @Test
    void concurrentQuoteRequests_SameProduct_AllSucceed() throws Exception {
        // Given - Multiple threads requesting quotes (read-only operation)
        int numberOfThreads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        CartRequest cartRequest = new CartRequest(List.of(
                new CartRequest.CartItem(highStockProduct.getId(), Integer.valueOf(5))));

        // When - Submit concurrent quote requests
        for (int i = 0; i < numberOfThreads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();

                    MvcResult result = mockMvc.perform(post("/cart/quote")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 200) {
                        successCount.incrementAndGet();
                    } else {
                        errorCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - All quote requests should succeed
        assertEquals(numberOfThreads, successCount.get(), "All quote requests should succeed");
        assertEquals(0, errorCount.get(), "No quote requests should fail");

        // Verify stock unchanged (quotes don't modify stock)
        Product unchangedProduct = productRepository.findById(highStockProduct.getId()).orElseThrow();
        assertEquals(1000, unchangedProduct.getStock().intValue(), "Stock should remain unchanged");
    }

    @Test
    void mixedConcurrentOperations_QuotesAndConfirms_HandledCorrectly() throws Exception {
        // Given - Mix of quote and confirm operations
        int quoteThreads = 5;
        int confirmThreads = 3;
        int totalThreads = quoteThreads + confirmThreads;

        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(totalThreads);

        AtomicInteger quoteSuccessCount = new AtomicInteger(0);
        AtomicInteger confirmSuccessCount = new AtomicInteger(0);

        CartRequest cartRequest = new CartRequest(List.of(
                new CartRequest.CartItem(limitedStockProduct.getId(), Integer.valueOf(1))));

        // Submit quote requests
        for (int i = 0; i < quoteThreads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();

                    MvcResult result = mockMvc.perform(post("/cart/quote")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 200) {
                        quoteSuccessCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Expected for some requests
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        // Submit confirm requests
        for (int i = 0; i < confirmThreads; i++) {
            final int requestId = i;
            executor.submit(() -> {
                try {
                    startLatch.await();

                    String idempotencyKey = "mixed-test-" + requestId;
                    MvcResult result = mockMvc.perform(post("/cart/confirm")
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 201) {
                        confirmSuccessCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Expected for some requests
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - Verify results
        assertEquals(quoteThreads, quoteSuccessCount.get(), "All quote requests should succeed");
        assertTrue(confirmSuccessCount.get() > 0, "At least one confirm should succeed");
        assertTrue(confirmSuccessCount.get() <= limitedStockProduct.getStock(),
                "Confirm successes should not exceed available stock");

        // Verify final stock reflects successful confirmations
        Product finalProduct = productRepository.findById(limitedStockProduct.getId()).orElseThrow();
        int expectedFinalStock = 5 - confirmSuccessCount.get();
        assertEquals(expectedFinalStock, finalProduct.getStock().intValue(),
                "Final stock should reflect successful confirmations: " + confirmSuccessCount.get());
    }
}