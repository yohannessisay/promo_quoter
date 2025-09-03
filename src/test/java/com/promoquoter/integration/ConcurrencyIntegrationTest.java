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
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional
    void setUp() {
        // Clean up
        orderRepository.deleteAll();
        productRepository.deleteAll();

        // Create products with different stock levels
        limitedStockProduct = new Product("Limited Edition", ProductCategory.ELECTRONICS, new BigDecimal("100.00"), 10);
        highStockProduct = new Product("High Stock Item", ProductCategory.CLOTHING, new BigDecimal("50.00"), 1000);

        limitedStockProduct = productRepository.save(limitedStockProduct);
        highStockProduct = productRepository.save(highStockProduct);
    }

    @Test
    void concurrentCartConfirmations_ExactStockLimit_OnlyCorrectNumberSucceed() throws Exception {
        // Given
        int availableStock = 10;
        int numberOfThreads = 20; // More threads than available stock
        int quantityPerRequest = 1;

        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        
        List<Future<Integer>> futures = new ArrayList<>();

        // When - Submit all requests simultaneously
        for (int i = 0; i < numberOfThreads; i++) {
            final int requestId = i;
            Future<Integer> future = executor.submit(() -> {
                try {
                    startLatch.await(); // Wait for all threads to be ready
                    
                    CartRequest cartRequest = new CartRequest(List.of(
                        new CartRequest.CartItem(limitedStockProduct.getId(), quantityPerRequest)
                    ));

                    String idempotencyKey = "concurrent-exact-" + requestId;
                    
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
                        errorCount.incrementAndGet();
                    }
                    return status;
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                    return 500;
                } finally {
                    completionLatch.countDown();
                }
            });
            futures.add(future);
        }

        // Start all threads simultaneously
        startLatch.countDown();
        
        // Wait for all to complete
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - Exactly 10 should succeed, 10 should get conflicts
        assertEquals(availableStock, successCount.get(), 
            "Exactly " + availableStock + " requests should succeed");
        assertEquals(numberOfThreads - availableStock, conflictCount.get(), 
            "Remaining requests should get conflict status");
        assertEquals(0, errorCount.get(), "No requests should error");

        // Verify final stock is 0
        Product finalProduct = productRepository.findById(limitedStockProduct.getId()).orElseThrow();
        assertEquals(0, finalProduct.getStock());

        // Verify exactly 10 orders were created
        assertEquals(10, orderRepository.count());
    }

    @Test
    void concurrentCartConfirmations_MultipleItems_AtomicReservation() throws Exception {
        // Given - Multiple products in cart
        int numberOfThreads = 15;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        // When - Each thread tries to reserve 1 limited item + 5 high stock items
        for (int i = 0; i < numberOfThreads; i++) {
            final int requestId = i;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    
                    CartRequest cartRequest = new CartRequest(List.of(
                        new CartRequest.CartItem(limitedStockProduct.getId(), 1), // Only 10 available
                        new CartRequest.CartItem(highStockProduct.getId(), 5)     // 1000 available
                    ));

                    String idempotencyKey = "concurrent-multi-" + requestId;
                    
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
                    // Expected for some requests
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - Only 10 should succeed (limited by the limited stock product)
        assertEquals(10, successCount.get());
        assertEquals(5, conflictCount.get());

        // Verify stock levels
        Product finalLimitedProduct = productRepository.findById(limitedStockProduct.getId()).orElseThrow();
        Product finalHighStockProduct = productRepository.findById(highStockProduct.getId()).orElseThrow();
        
        assertEquals(0, finalLimitedProduct.getStock());
        assertEquals(950, finalHighStockProduct.getStock()); // 1000 - (10 * 5)
    }

    @Test
    void concurrentCartConfirmations_SameIdempotencyKey_OnlyOneSucceeds() throws Exception {
        // Given - Same idempotency key used by multiple threads
        String sharedIdempotencyKey = UUID.randomUUID().toString();
        int numberOfThreads = 10;
        
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(numberOfThreads);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger duplicateCount = new AtomicInteger(0);
        List<String> orderIds = new CopyOnWriteArrayList<>();

        // When - Multiple threads use same idempotency key
        for (int i = 0; i < numberOfThreads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    
                    CartRequest cartRequest = new CartRequest(List.of(
                        new CartRequest.CartItem(highStockProduct.getId(), 1)
                    ));
                    
                    MvcResult result = mockMvc.perform(post("/cart/confirm")
                            .header("Idempotency-Key", sharedIdempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(cartRequest)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 201) {
                        CartConfirmResponse response = objectMapper.readValue(
                            result.getResponse().getContentAsString(), CartConfirmResponse.class);
                        orderIds.add(response.getOrderId().toString());
                        successCount.incrementAndGet();
                    } else {
                        duplicateCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Handle exceptions
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - All successful responses should have the same order ID
        assertTrue(successCount.get() >= 1, "At least one request should succeed");
        assertEquals(1, orderIds.stream().distinct().count(), 
            "All successful responses should have the same order ID");
        
        // Verify only 1 unit of stock was reserved
        Product finalProduct = productRepository.findById(highStockProduct.getId()).orElseThrow();
        assertEquals(999, finalProduct.getStock()); // 1000 - 1

        // Verify only 1 order was created
        assertEquals(1, orderRepository.count());
    }

    @Test
    void concurrentCartConfirmations_DifferentProducts_NoInterference() throws Exception {
        // Given - Create multiple products with limited stock
        Product product1 = new Product("Product 1", ProductCategory.ELECTRONICS, new BigDecimal("100.00"), 5);
        Product product2 = new Product("Product 2", ProductCategory.CLOTHING, new BigDecimal("50.00"), 5);
        Product product3 = new Product("Product 3", ProductCategory.BOOKS, new BigDecimal("25.00"), 5);
        
        product1 = productRepository.save(product1);
        product2 = productRepository.save(product2);
        product3 = productRepository.save(product3);

        int threadsPerProduct = 7; // More than available stock per product
        int totalThreads = threadsPerProduct * 3;
        
        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(totalThreads);
        
        AtomicInteger totalSuccessCount = new AtomicInteger(0);
        AtomicInteger totalConflictCount = new AtomicInteger(0);

        // When - Concurrent requests for different products
        List<Product> products = List.of(product1, product2, product3);
        for (int productIndex = 0; productIndex < products.size(); productIndex++) {
            Product product = products.get(productIndex);
            for (int i = 0; i < threadsPerProduct; i++) {
                final int requestId = productIndex * threadsPerProduct + i;
                executor.submit(() -> {
                    try {
                        startLatch.await();
                        
                        CartRequest cartRequest = new CartRequest(List.of(
                            new CartRequest.CartItem(product.getId(), 1)
                        ));

                        String idempotencyKey = "concurrent-different-" + requestId;
                        
                        MvcResult result = mockMvc.perform(post("/cart/confirm")
                                .header("Idempotency-Key", idempotencyKey)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(cartRequest)))
                                .andReturn();

                        if (result.getResponse().getStatus() == 201) {
                            totalSuccessCount.incrementAndGet();
                        } else if (result.getResponse().getStatus() == 409) {
                            totalConflictCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        // Handle exceptions
                    } finally {
                        completionLatch.countDown();
                    }
                });
            }
        }

        startLatch.countDown();
        completionLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - Each product should have exactly 5 successful reservations
        assertEquals(15, totalSuccessCount.get()); // 5 per product * 3 products
        assertEquals(6, totalConflictCount.get());  // 2 conflicts per product * 3 products

        // Verify each product has 0 stock remaining
        Product finalProduct1 = productRepository.findById(product1.getId()).orElseThrow();
        Product finalProduct2 = productRepository.findById(product2.getId()).orElseThrow();
        Product finalProduct3 = productRepository.findById(product3.getId()).orElseThrow();
        
        assertEquals(0, finalProduct1.getStock());
        assertEquals(0, finalProduct2.getStock());
        assertEquals(0, finalProduct3.getStock());
    }

    @Test
    void concurrentCartConfirmations_HighVolumeLoad_SystemStability() throws Exception {
        // Given - High volume concurrent load test
        int numberOfThreads = 50;
        int requestsPerThread = 5;
        int totalRequests = numberOfThreads * requestsPerThread;
        
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch completionLatch = new CountDownLatch(totalRequests);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        // When - High volume concurrent requests
        for (int thread = 0; thread < numberOfThreads; thread++) {
            final int threadId = thread;
            for (int request = 0; request < requestsPerThread; request++) {
                final int requestId = request;
                executor.submit(() -> {
                    try {
                        CartRequest cartRequest = new CartRequest(List.of(
                            new CartRequest.CartItem(highStockProduct.getId(), 1)
                        ));

                        String idempotencyKey = "load-test-" + threadId + "-" + requestId;
                        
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
                            errorCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        errorCount.incrementAndGet();
                    } finally {
                        completionLatch.countDown();
                    }
                });
            }
        }

        // Wait for all requests to complete
        boolean completed = completionLatch.await(60, TimeUnit.SECONDS);
        executor.shutdown();

        // Then - System should handle load gracefully
        assertTrue(completed, "All requests should complete within timeout");
        assertEquals(totalRequests, successCount.get() + conflictCount.get() + errorCount.get(),
            "All requests should be accounted for");
        
        // Most requests should succeed (high stock product)
        assertTrue(successCount.get() > totalRequests * 0.8, 
            "Most requests should succeed with high stock product");
        
        // Error rate should be minimal
        assertTrue(errorCount.get() < totalRequests * 0.05, 
            "Error rate should be less than 5%");

        // Verify stock consistency
        Product finalProduct = productRepository.findById(highStockProduct.getId()).orElseThrow();
        assertEquals(1000 - successCount.get(), finalProduct.getStock().intValue(),
            "Final stock should equal initial stock minus successful reservations");
    }
}