package com.promoquoter.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CartConfirmResponseTest {
    
    private Validator validator;
    
    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }
    
    @Test
    void testValidCartConfirmResponse() {
        // Given
        UUID orderId = UUID.randomUUID();
        BigDecimal finalPrice = new BigDecimal("25.00");
        List<CartConfirmResponse.ReservedItem> reservedItems = new ArrayList<>();
        reservedItems.add(new CartConfirmResponse.ReservedItem(UUID.randomUUID(), 2));
        
        CartConfirmResponse response = new CartConfirmResponse(orderId, finalPrice, reservedItems);
        
        // When
        Set<ConstraintViolation<CartConfirmResponse>> violations = validator.validate(response);
        
        // Then
        assertTrue(violations.isEmpty());
        assertEquals(orderId, response.getOrderId());
        assertEquals(finalPrice, response.getFinalPrice());
        assertEquals(1, response.getReservedItems().size());
    }
    
    @Test
    void testCartConfirmResponseWithNullOrderId() {
        // Given
        CartConfirmResponse response = new CartConfirmResponse();
        response.setOrderId(null);
        response.setFinalPrice(new BigDecimal("25.00"));
        response.setReservedItems(new ArrayList<>());
        
        // When
        Set<ConstraintViolation<CartConfirmResponse>> violations = validator.validate(response);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("orderId")));
    }
    
    @Test
    void testCartConfirmResponseWithNullFinalPrice() {
        // Given
        CartConfirmResponse response = new CartConfirmResponse();
        response.setOrderId(UUID.randomUUID());
        response.setFinalPrice(null);
        response.setReservedItems(new ArrayList<>());
        
        // When
        Set<ConstraintViolation<CartConfirmResponse>> violations = validator.validate(response);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("finalPrice")));
    }
    
    @Test
    void testCartConfirmResponseWithZeroFinalPrice() {
        // Given
        CartConfirmResponse response = new CartConfirmResponse();
        response.setOrderId(UUID.randomUUID());
        response.setFinalPrice(BigDecimal.ZERO);
        response.setReservedItems(new ArrayList<>());
        
        // When
        Set<ConstraintViolation<CartConfirmResponse>> violations = validator.validate(response);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("finalPrice")));
    }
    
    @Test
    void testCartConfirmResponseWithNegativeFinalPrice() {
        // Given
        CartConfirmResponse response = new CartConfirmResponse();
        response.setOrderId(UUID.randomUUID());
        response.setFinalPrice(new BigDecimal("-10.00"));
        response.setReservedItems(new ArrayList<>());
        
        // When
        Set<ConstraintViolation<CartConfirmResponse>> violations = validator.validate(response);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("finalPrice")));
    }
    
    @Test
    void testReservedItemValid() {
        // Given
        CartConfirmResponse.ReservedItem item = new CartConfirmResponse.ReservedItem(UUID.randomUUID(), 3);
        
        // When
        Set<ConstraintViolation<CartConfirmResponse.ReservedItem>> violations = validator.validate(item);
        
        // Then
        assertTrue(violations.isEmpty());
    }
    
    @Test
    void testReservedItemWithNullProductId() {
        // Given
        CartConfirmResponse.ReservedItem item = new CartConfirmResponse.ReservedItem();
        item.setProductId(null);
        item.setReservedQuantity(3);
        
        // When
        Set<ConstraintViolation<CartConfirmResponse.ReservedItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("productId")));
    }
    
    @Test
    void testReservedItemWithZeroQuantity() {
        // Given
        CartConfirmResponse.ReservedItem item = new CartConfirmResponse.ReservedItem();
        item.setProductId(UUID.randomUUID());
        item.setReservedQuantity(0);
        
        // When
        Set<ConstraintViolation<CartConfirmResponse.ReservedItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("reservedQuantity")));
    }
    
    @Test
    void testReservedItemWithNegativeQuantity() {
        // Given
        CartConfirmResponse.ReservedItem item = new CartConfirmResponse.ReservedItem();
        item.setProductId(UUID.randomUUID());
        item.setReservedQuantity(-1);
        
        // When
        Set<ConstraintViolation<CartConfirmResponse.ReservedItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("reservedQuantity")));
    }
    
    @Test
    void testCartConfirmResponseWithInvalidReservedItems() {
        // Given
        UUID orderId = UUID.randomUUID();
        BigDecimal finalPrice = new BigDecimal("25.00");
        List<CartConfirmResponse.ReservedItem> reservedItems = new ArrayList<>();
        
        // Add invalid reserved item
        CartConfirmResponse.ReservedItem invalidItem = new CartConfirmResponse.ReservedItem();
        invalidItem.setProductId(null); // Invalid
        invalidItem.setReservedQuantity(2);
        reservedItems.add(invalidItem);
        
        CartConfirmResponse response = new CartConfirmResponse(orderId, finalPrice, reservedItems);
        
        // When
        Set<ConstraintViolation<CartConfirmResponse>> violations = validator.validate(response);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().contains("reservedItems")));
    }
}