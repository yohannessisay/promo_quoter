package com.promoquoter.service;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.exception.InsufficientStockException;
import com.promoquoter.exception.ProductNotFoundException;
import com.promoquoter.exception.StockReservationException;
import com.promoquoter.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Product testProduct;
    private UUID productId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        testProduct = new Product("Test Product", ProductCategory.ELECTRONICS, new BigDecimal("10.00"), 100);
        testProduct.setId(productId);
        testProduct.setVersion(1L);
    }

    @Test
    void checkAvailability_SufficientStock_ReturnsTrue() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        Map<UUID, Integer> productQuantities = Map.of(productId, 50);

        // When
        boolean result = inventoryService.checkAvailability(productQuantities);

        // Then
        assertTrue(result);
        verify(productRepository).findById(productId);
    }

    @Test
    void checkAvailability_InsufficientStock_ReturnsFalse() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        Map<UUID, Integer> productQuantities = Map.of(productId, 150);

        // When
        boolean result = inventoryService.checkAvailability(productQuantities);

        // Then
        assertFalse(result);
        verify(productRepository).findById(productId);
    }

    @Test
    void checkAvailability_ProductNotFound_ThrowsException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        Map<UUID, Integer> productQuantities = Map.of(productId, 50);

        // When & Then
        assertThrows(ProductNotFoundException.class, 
            () -> inventoryService.checkAvailability(productQuantities));
        verify(productRepository).findById(productId);
    }

    @Test
    void reserveStock_SufficientStock_Success() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);
        Map<UUID, Integer> productQuantities = Map.of(productId, 30);

        // When
        inventoryService.reserveStock(productQuantities);

        // Then
        verify(productRepository, times(2)).findById(productId); // Called twice in reserveStock
        verify(productRepository).save(testProduct);
        assertEquals(70, testProduct.getStock()); // 100 - 30 = 70
    }

    @Test
    void reserveStock_InsufficientStock_ThrowsException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        Map<UUID, Integer> productQuantities = Map.of(productId, 150);

        // When & Then
        InsufficientStockException exception = assertThrows(InsufficientStockException.class,
            () -> inventoryService.reserveStock(productQuantities));
        
        assertEquals(productId, exception.getProductId());
        assertEquals(150, exception.getRequestedQuantity());
        assertEquals(100, exception.getAvailableStock());
        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
    }

    @Test
    void reserveStock_ProductNotFound_ThrowsException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        Map<UUID, Integer> productQuantities = Map.of(productId, 50);

        // When & Then
        assertThrows(ProductNotFoundException.class,
            () -> inventoryService.reserveStock(productQuantities));
        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
    }

    @Test
    void reserveStock_OptimisticLockingFailure_ThrowsStockReservationException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenThrow(new OptimisticLockingFailureException("Concurrent modification"));
        Map<UUID, Integer> productQuantities = Map.of(productId, 30);

        // When & Then
        StockReservationException exception = assertThrows(StockReservationException.class,
            () -> inventoryService.reserveStock(productQuantities));
        
        assertTrue(exception.getMessage().contains("concurrent modification"));
        assertNotNull(exception.getCause());
        assertTrue(exception.getCause() instanceof OptimisticLockingFailureException);
    }

    @Test
    void reserveStock_SingleProduct_Success() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        // When
        inventoryService.reserveStock(productId, 25);

        // Then
        verify(productRepository, times(2)).findById(productId);
        verify(productRepository).save(testProduct);
        assertEquals(75, testProduct.getStock()); // 100 - 25 = 75
    }

    @Test
    void reserveStock_MultipleProducts_Success() {
        // Given
        UUID productId2 = UUID.randomUUID();
        Product testProduct2 = new Product("Test Product 2", ProductCategory.CLOTHING, new BigDecimal("20.00"), 50);
        testProduct2.setId(productId2);
        testProduct2.setVersion(1L);

        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        when(productRepository.findById(productId2)).thenReturn(Optional.of(testProduct2));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct, testProduct2);

        Map<UUID, Integer> productQuantities = Map.of(
            productId, 30,
            productId2, 20
        );

        // When
        inventoryService.reserveStock(productQuantities);

        // Then
        verify(productRepository, times(4)).findById(any()); // 2 products x 2 calls each
        verify(productRepository, times(2)).save(any());
        assertEquals(70, testProduct.getStock()); // 100 - 30 = 70
        assertEquals(30, testProduct2.getStock()); // 50 - 20 = 30
    }

    @Test
    void getAvailableStock_ProductExists_ReturnsStock() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));

        // When
        Integer stock = inventoryService.getAvailableStock(productId);

        // Then
        assertEquals(100, stock);
        verify(productRepository).findById(productId);
    }

    @Test
    void getAvailableStock_ProductNotFound_ThrowsException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ProductNotFoundException.class,
            () -> inventoryService.getAvailableStock(productId));
        verify(productRepository).findById(productId);
    }

    @Test
    void releaseStock_Success() {
        // Given
        testProduct.setStock(70); // Simulate already reserved stock
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);
        Map<UUID, Integer> productQuantities = Map.of(productId, 30);

        // When
        inventoryService.releaseStock(productQuantities);

        // Then
        verify(productRepository).findById(productId);
        verify(productRepository).save(testProduct);
        assertEquals(100, testProduct.getStock()); // 70 + 30 = 100
    }

    @Test
    void releaseStock_ProductNotFound_ThrowsException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        Map<UUID, Integer> productQuantities = Map.of(productId, 30);

        // When & Then
        assertThrows(ProductNotFoundException.class,
            () -> inventoryService.releaseStock(productQuantities));
        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
    }

    @Test
    void releaseStock_OptimisticLockingFailure_ThrowsStockReservationException() {
        // Given
        when(productRepository.findById(productId)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenThrow(new OptimisticLockingFailureException("Concurrent modification"));
        Map<UUID, Integer> productQuantities = Map.of(productId, 30);

        // When & Then
        StockReservationException exception = assertThrows(StockReservationException.class,
            () -> inventoryService.releaseStock(productQuantities));
        
        assertTrue(exception.getMessage().contains("release failed"));
        assertNotNull(exception.getCause());
        assertTrue(exception.getCause() instanceof OptimisticLockingFailureException);
    }
}