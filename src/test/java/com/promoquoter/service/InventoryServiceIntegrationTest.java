package com.promoquoter.service;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.exception.InsufficientStockException;
import com.promoquoter.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class InventoryServiceIntegrationTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductRepository productRepository;

    private Product testProduct;

    @BeforeEach
    @Transactional
    void setUp() {
        // Clean up any existing products
        productRepository.deleteAll();
        
        testProduct = new Product("Integration Test Product", ProductCategory.ELECTRONICS, new BigDecimal("50.00"), 100);
        testProduct = productRepository.saveAndFlush(testProduct);
    }

    @Test
    @Transactional
    void stockReservation_ExactStockAmount_Success() {
        // Given
        UUID productId = testProduct.getId();

        // When - Reserve exact stock amount
        inventoryService.reserveStock(productId, 100);

        // Then
        Product updatedProduct = productRepository.findById(productId).orElseThrow();
        assertEquals(0, updatedProduct.getStock());
    }

    @Test
    @Transactional
    void stockReservation_ExceedsStock_ThrowsException() {
        // Given
        UUID productId = testProduct.getId();

        // When & Then
        InsufficientStockException exception = assertThrows(InsufficientStockException.class,
            () -> inventoryService.reserveStock(productId, 101));
        
        assertEquals(productId, exception.getProductId());
        assertEquals(101, exception.getRequestedQuantity());
        assertEquals(100, exception.getAvailableStock());
        
        // Verify stock unchanged
        Product unchangedProduct = productRepository.findById(productId).orElseThrow();
        assertEquals(100, unchangedProduct.getStock());
    }

    @Test
    @Transactional
    void multipleProductReservation_PartialFailure_NoReservation() {
        // Given
        Product product2 = new Product("Product 2", ProductCategory.CLOTHING, new BigDecimal("30.00"), 10);
        product2 = productRepository.save(product2);
        
        UUID productId1 = testProduct.getId();
        UUID productId2 = product2.getId();
        
        Map<UUID, Integer> productQuantities = Map.of(
            productId1, 50,  // This should succeed
            productId2, 20   // This should fail (only 10 in stock)
        );

        // When & Then - Should fail and not reserve any stock
        assertThrows(InsufficientStockException.class,
            () -> inventoryService.reserveStock(productQuantities));
        
        // Verify no stock was reserved for either product
        Product unchangedProduct1 = productRepository.findById(productId1).orElseThrow();
        Product unchangedProduct2 = productRepository.findById(productId2).orElseThrow();
        
        assertEquals(100, unchangedProduct1.getStock());
        assertEquals(10, unchangedProduct2.getStock());
    }

    @Test
    @Transactional
    void stockReleaseAndReservation_Cycle_MaintainsConsistency() {
        // Given
        UUID productId = testProduct.getId();
        
        // When - Reserve, then release, then reserve again
        inventoryService.reserveStock(productId, 30);
        
        Product afterReservation = productRepository.findById(productId).orElseThrow();
        assertEquals(70, afterReservation.getStock());
        
        inventoryService.releaseStock(Map.of(productId, 30));
        
        Product afterRelease = productRepository.findById(productId).orElseThrow();
        assertEquals(100, afterRelease.getStock());
        
        inventoryService.reserveStock(productId, 40);
        
        // Then
        Product finalProduct = productRepository.findById(productId).orElseThrow();
        assertEquals(60, finalProduct.getStock());
    }

    @Test
    @Transactional
    void checkAvailability_ReflectsCurrentState() {
        // Given
        UUID productId = testProduct.getId();

        // When - Reserve stock and check availability
        inventoryService.reserveStock(productId, 60);

        // Then - Availability check should reflect updated stock
        boolean canReserve50 = inventoryService.checkAvailability(Map.of(productId, 50));
        boolean canReserve30 = inventoryService.checkAvailability(Map.of(productId, 30));
        
        assertFalse(canReserve50, "Should not be able to reserve 50 when only 40 available");
        assertTrue(canReserve30, "Should be able to reserve 30 when 40 available");
        
        assertEquals(40, inventoryService.getAvailableStock(productId));
    }

    @Test
    @Transactional
    void optimisticLocking_VersionIncrementsOnUpdate() {
        // Given
        UUID productId = testProduct.getId();
        Long initialVersion = testProduct.getVersion();

        // When - Reserve stock
        inventoryService.reserveStock(productId, 25);

        // Then - Version should increment
        // Flush and clear to ensure we get the updated entity from database
        productRepository.flush();
        Product updatedProduct = productRepository.findById(productId).orElseThrow();
        assertEquals(75, updatedProduct.getStock());
        assertTrue(updatedProduct.getVersion() > initialVersion, 
            String.format("Version should increment after update. Initial: %d, Updated: %d", 
                         initialVersion, updatedProduct.getVersion()));
    }
}