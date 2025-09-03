package com.promoquoter.service;

import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.exception.ProductNotFoundException;
import com.promoquoter.promotion.CartCalculation;
import com.promoquoter.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private PromotionEngine promotionEngine;

    @InjectMocks
    private CartService cartService;

    private Product testProduct1;
    private Product testProduct2;
    private UUID productId1;
    private UUID productId2;

    @BeforeEach
    void setUp() {
        productId1 = UUID.randomUUID();
        productId2 = UUID.randomUUID();
        
        testProduct1 = new Product();
        testProduct1.setId(productId1);
        testProduct1.setName("Test Product 1");
        testProduct1.setCategory(ProductCategory.ELECTRONICS);
        testProduct1.setPrice(new BigDecimal("10.00"));
        testProduct1.setStock(100);

        testProduct2 = new Product();
        testProduct2.setId(productId2);
        testProduct2.setName("Test Product 2");
        testProduct2.setCategory(ProductCategory.CLOTHING);
        testProduct2.setPrice(new BigDecimal("25.50"));
        testProduct2.setStock(50);
    }

    @Test
    void calculateQuote_WithValidSingleItem_ShouldReturnCorrectQuote() {
        // Arrange
        CartRequest.CartItem cartItem = new CartRequest.CartItem(productId1, 2);
        CartRequest request = new CartRequest(Collections.singletonList(cartItem));
        
        when(productRepository.findById(productId1)).thenReturn(Optional.of(testProduct1));
        
        // Mock promotion engine to return calculation without modifications
        when(promotionEngine.applyPromotions(any(CartCalculation.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CartResponse response = cartService.calculateQuote(request);

        // Assert
        assertNotNull(response);
        assertEquals(1, response.getItems().size());
        
        CartResponse.CartLineItem lineItem = response.getItems().get(0);
        assertEquals(productId1, lineItem.getProductId());
        assertEquals("Test Product 1", lineItem.getProductName());
        assertEquals(2, lineItem.getQuantity());
        assertEquals(new BigDecimal("10.00"), lineItem.getUnitPrice());
        assertEquals(new BigDecimal("20.00"), lineItem.getLineTotal());
        assertEquals(new BigDecimal("0.00"), lineItem.getDiscountApplied());
        assertEquals(new BigDecimal("20.00"), lineItem.getFinalLineTotal());
        
        assertEquals(new BigDecimal("20.00"), response.getSubtotal());
        assertEquals(new BigDecimal("0.00"), response.getTotalDiscount());
        assertEquals(new BigDecimal("20.00"), response.getFinalTotal());
        assertEquals(0, response.getAppliedPromotions().size());
        
        verify(productRepository).findById(productId1);
        verify(promotionEngine).applyPromotions(any(CartCalculation.class));
    }

    @Test
    void calculateQuote_WithMultipleItems_ShouldReturnCorrectQuote() {
        // Arrange
        List<CartRequest.CartItem> cartItems = Arrays.asList(
            new CartRequest.CartItem(productId1, 1),
            new CartRequest.CartItem(productId2, 3)
        );
        CartRequest request = new CartRequest(cartItems);
        
        when(productRepository.findById(productId1)).thenReturn(Optional.of(testProduct1));
        when(productRepository.findById(productId2)).thenReturn(Optional.of(testProduct2));
        
        when(promotionEngine.applyPromotions(any(CartCalculation.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CartResponse response = cartService.calculateQuote(request);

        // Assert
        assertNotNull(response);
        assertEquals(2, response.getItems().size());
        
        // Verify first item
        CartResponse.CartLineItem item1 = response.getItems().get(0);
        assertEquals(productId1, item1.getProductId());
        assertEquals(new BigDecimal("10.00"), item1.getFinalLineTotal());
        
        // Verify second item
        CartResponse.CartLineItem item2 = response.getItems().get(1);
        assertEquals(productId2, item2.getProductId());
        assertEquals(new BigDecimal("76.50"), item2.getFinalLineTotal());
        
        assertEquals(new BigDecimal("86.50"), response.getSubtotal());
        assertEquals(new BigDecimal("86.50"), response.getFinalTotal());
        
        verify(productRepository).findById(productId1);
        verify(productRepository).findById(productId2);
    }

    @Test
    void calculateQuote_WithPromotionsApplied_ShouldReturnDiscountedQuote() {
        // Arrange
        CartRequest.CartItem cartItem = new CartRequest.CartItem(productId1, 2);
        CartRequest request = new CartRequest(Collections.singletonList(cartItem));
        
        when(productRepository.findById(productId1)).thenReturn(Optional.of(testProduct1));
        
        // Mock promotion engine to apply a discount
        when(promotionEngine.applyPromotions(any(CartCalculation.class)))
            .thenAnswer(invocation -> {
                CartCalculation calculation = invocation.getArgument(0);
                // Apply a $5 discount to the first item
                calculation.getItems().get(0).applyDiscount(new BigDecimal("5.00"));
                // Add applied promotion
                calculation.addAppliedPromotion(new CartCalculation.AppliedPromotion(
                    "PERCENT_OFF_CATEGORY", 
                    "25% off Electronics", 
                    new BigDecimal("5.00")
                ));
                return calculation;
            });

        // Act
        CartResponse response = cartService.calculateQuote(request);

        // Assert
        assertNotNull(response);
        assertEquals(1, response.getItems().size());
        
        CartResponse.CartLineItem lineItem = response.getItems().get(0);
        assertEquals(new BigDecimal("20.00"), lineItem.getLineTotal());
        assertEquals(new BigDecimal("5.00"), lineItem.getDiscountApplied());
        assertEquals(new BigDecimal("15.00"), lineItem.getFinalLineTotal());
        
        assertEquals(new BigDecimal("20.00"), response.getSubtotal());
        assertEquals(new BigDecimal("5.00"), response.getTotalDiscount());
        assertEquals(new BigDecimal("15.00"), response.getFinalTotal());
        
        assertEquals(1, response.getAppliedPromotions().size());
        CartResponse.AppliedPromotionDto promotion = response.getAppliedPromotions().get(0);
        assertEquals("PERCENT_OFF_CATEGORY", promotion.getType());
        assertEquals("25% off Electronics", promotion.getDescription());
        assertEquals(new BigDecimal("5.00"), promotion.getDiscountAmount());
    }

    @Test
    void calculateQuote_WithNonExistentProduct_ShouldThrowProductNotFoundException() {
        // Arrange
        UUID nonExistentProductId = UUID.randomUUID();
        CartRequest.CartItem cartItem = new CartRequest.CartItem(nonExistentProductId, 1);
        CartRequest request = new CartRequest(Collections.singletonList(cartItem));
        
        when(productRepository.findById(nonExistentProductId)).thenReturn(Optional.empty());

        // Act & Assert
        ProductNotFoundException exception = assertThrows(
            ProductNotFoundException.class,
            () -> cartService.calculateQuote(request)
        );
        
        assertEquals(nonExistentProductId, exception.getProductId());
        assertTrue(exception.getMessage().contains(nonExistentProductId.toString()));
        
        verify(productRepository).findById(nonExistentProductId);
        verifyNoInteractions(promotionEngine);
    }

    @Test
    void calculateQuote_WithNullRequest_ShouldThrowIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> cartService.calculateQuote(null)
        );
        
        assertEquals("Cart request cannot be null", exception.getMessage());
        verifyNoInteractions(productRepository, promotionEngine);
    }

    @Test
    void calculateQuote_WithNullItems_ShouldThrowIllegalArgumentException() {
        // Arrange
        CartRequest request = new CartRequest();
        request.setItems(null);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> cartService.calculateQuote(request)
        );
        
        assertEquals("Cart items cannot be null or empty", exception.getMessage());
        verifyNoInteractions(productRepository, promotionEngine);
    }

    @Test
    void calculateQuote_WithEmptyItems_ShouldThrowIllegalArgumentException() {
        // Arrange
        CartRequest request = new CartRequest(Collections.emptyList());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> cartService.calculateQuote(request)
        );
        
        assertEquals("Cart items cannot be null or empty", exception.getMessage());
        verifyNoInteractions(productRepository, promotionEngine);
    }

    @Test
    void calculateQuote_WithPromotionEngineException_ShouldPropagateException() {
        // Arrange
        CartRequest.CartItem cartItem = new CartRequest.CartItem(productId1, 1);
        CartRequest request = new CartRequest(Collections.singletonList(cartItem));
        
        when(productRepository.findById(productId1)).thenReturn(Optional.of(testProduct1));
        when(promotionEngine.applyPromotions(any(CartCalculation.class)))
            .thenThrow(new RuntimeException("Promotion engine error"));

        // Act & Assert
        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> cartService.calculateQuote(request)
        );
        
        assertEquals("Promotion engine error", exception.getMessage());
        verify(productRepository).findById(productId1);
        verify(promotionEngine).applyPromotions(any(CartCalculation.class));
    }

    @Test
    void calculateQuote_WithZeroQuantity_ShouldCalculateCorrectly() {
        // Note: This test assumes validation allows zero quantity
        // In practice, this might be prevented by validation annotations
        CartRequest.CartItem cartItem = new CartRequest.CartItem(productId1, 0);
        CartRequest request = new CartRequest(Collections.singletonList(cartItem));
        
        when(productRepository.findById(productId1)).thenReturn(Optional.of(testProduct1));
        when(promotionEngine.applyPromotions(any(CartCalculation.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CartResponse response = cartService.calculateQuote(request);

        // Assert
        assertNotNull(response);
        assertEquals(1, response.getItems().size());
        
        CartResponse.CartLineItem lineItem = response.getItems().get(0);
        assertEquals(0, lineItem.getQuantity());
        assertEquals(new BigDecimal("0.00"), lineItem.getLineTotal());
        assertEquals(new BigDecimal("0.00"), response.getSubtotal());
        assertEquals(new BigDecimal("0.00"), response.getFinalTotal());
    }

    @Test
    void calculateQuote_WithLargeQuantity_ShouldCalculateCorrectly() {
        // Arrange
        CartRequest.CartItem cartItem = new CartRequest.CartItem(productId1, 1000);
        CartRequest request = new CartRequest(Collections.singletonList(cartItem));
        
        when(productRepository.findById(productId1)).thenReturn(Optional.of(testProduct1));
        when(promotionEngine.applyPromotions(any(CartCalculation.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CartResponse response = cartService.calculateQuote(request);

        // Assert
        assertNotNull(response);
        assertEquals(1, response.getItems().size());
        
        CartResponse.CartLineItem lineItem = response.getItems().get(0);
        assertEquals(1000, lineItem.getQuantity());
        assertEquals(new BigDecimal("10000.00"), lineItem.getLineTotal());
        assertEquals(new BigDecimal("10000.00"), response.getSubtotal());
        assertEquals(new BigDecimal("10000.00"), response.getFinalTotal());
    }
}