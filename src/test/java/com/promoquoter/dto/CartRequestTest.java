package com.promoquoter.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CartRequestTest {
    
    private Validator validator;
    
    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }
    
    @Test
    void testValidCartRequest() {
        // Given
        List<CartRequest.CartItem> items = List.of(
            new CartRequest.CartItem(UUID.randomUUID(), 2),
            new CartRequest.CartItem(UUID.randomUUID(), 1)
        );
        CartRequest request = new CartRequest(items, "REGULAR");
        
        // When
        Set<ConstraintViolation<CartRequest>> violations = validator.validate(request);
        
        // Then
        assertTrue(violations.isEmpty());
        assertEquals(2, request.getItems().size());
        assertEquals("REGULAR", request.getCustomerSegment());
    }
    
    @Test
    void testCartRequestWithNullItems() {
        // Given
        CartRequest request = new CartRequest();
        request.setItems(null);
        
        // When
        Set<ConstraintViolation<CartRequest>> violations = validator.validate(request);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("Items list cannot be null")));
    }
    
    @Test
    void testCartRequestWithEmptyItems() {
        // Given
        CartRequest request = new CartRequest();
        request.setItems(new ArrayList<>());
        
        // When
        Set<ConstraintViolation<CartRequest>> violations = validator.validate(request);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("Items list cannot be empty")));
    }
    
    @Test
    void testCartItemValidation() {
        // Given
        CartRequest.CartItem validItem = new CartRequest.CartItem(UUID.randomUUID(), 5);
        
        // When
        Set<ConstraintViolation<CartRequest.CartItem>> violations = validator.validate(validItem);
        
        // Then
        assertTrue(violations.isEmpty());
        assertNotNull(validItem.getProductId());
        assertEquals(5, validItem.getQty());
    }
    
    @Test
    void testCartItemWithNullProductId() {
        // Given
        CartRequest.CartItem item = new CartRequest.CartItem();
        item.setProductId(null);
        item.setQty(1);
        
        // When
        Set<ConstraintViolation<CartRequest.CartItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("Product ID cannot be null")));
    }
    
    @Test
    void testCartItemWithNullQuantity() {
        // Given
        CartRequest.CartItem item = new CartRequest.CartItem();
        item.setProductId(UUID.randomUUID());
        item.setQty(null);
        
        // When
        Set<ConstraintViolation<CartRequest.CartItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("Quantity cannot be null")));
    }
    
    @Test
    void testCartItemWithZeroQuantity() {
        // Given
        CartRequest.CartItem item = new CartRequest.CartItem();
        item.setProductId(UUID.randomUUID());
        item.setQty(0);
        
        // When
        Set<ConstraintViolation<CartRequest.CartItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("Quantity must be positive")));
    }
    
    @Test
    void testCartItemWithNegativeQuantity() {
        // Given
        CartRequest.CartItem item = new CartRequest.CartItem();
        item.setProductId(UUID.randomUUID());
        item.setQty(-1);
        
        // When
        Set<ConstraintViolation<CartRequest.CartItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("Quantity must be positive")));
    }
    
    @Test
    void testCartRequestWithInvalidItems() {
        // Given
        List<CartRequest.CartItem> items = List.of(
            new CartRequest.CartItem(UUID.randomUUID(), 2),
            new CartRequest.CartItem(null, -1) // Invalid item
        );
        CartRequest request = new CartRequest(items);
        
        // When
        Set<ConstraintViolation<CartRequest>> violations = validator.validate(request);
        
        // Then
        assertFalse(violations.isEmpty());
        // Should have violations for the invalid item
        assertTrue(violations.size() >= 2); // At least null productId and negative quantity
    }
}