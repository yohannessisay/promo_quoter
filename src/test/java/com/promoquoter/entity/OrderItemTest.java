package com.promoquoter.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderItemTest {
    
    private Validator validator;
    
    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }
    
    @Test
    void testValidOrderItem() {
        // Given
        OrderItem item = new OrderItem(
            UUID.randomUUID(),
            "Product A",
            2,
            new BigDecimal("10.00"),
            new BigDecimal("20.00")
        );
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertTrue(violations.isEmpty());
    }
    
    @Test
    void testOrderItemWithNullProductId() {
        // Given
        OrderItem item = new OrderItem();
        item.setProductId(null);
        item.setProductName("Product A");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("10.00"));
        item.setLineTotal(new BigDecimal("10.00"));
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("productId")));
    }
    
    @Test
    void testOrderItemWithNullProductName() {
        // Given
        OrderItem item = new OrderItem();
        item.setProductId(UUID.randomUUID());
        item.setProductName(null);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("10.00"));
        item.setLineTotal(new BigDecimal("10.00"));
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("productName")));
    }
    
    @Test
    void testOrderItemWithZeroQuantity() {
        // Given
        OrderItem item = new OrderItem();
        item.setProductId(UUID.randomUUID());
        item.setProductName("Product A");
        item.setQuantity(0);
        item.setUnitPrice(new BigDecimal("10.00"));
        item.setLineTotal(new BigDecimal("10.00"));
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("quantity")));
    }
    
    @Test
    void testOrderItemWithNegativeQuantity() {
        // Given
        OrderItem item = new OrderItem();
        item.setProductId(UUID.randomUUID());
        item.setProductName("Product A");
        item.setQuantity(-1);
        item.setUnitPrice(new BigDecimal("10.00"));
        item.setLineTotal(new BigDecimal("10.00"));
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("quantity")));
    }
    
    @Test
    void testOrderItemWithZeroUnitPrice() {
        // Given
        OrderItem item = new OrderItem();
        item.setProductId(UUID.randomUUID());
        item.setProductName("Product A");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.ZERO);
        item.setLineTotal(new BigDecimal("10.00"));
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("unitPrice")));
    }
    
    @Test
    void testOrderItemWithNegativeLineTotal() {
        // Given
        OrderItem item = new OrderItem();
        item.setProductId(UUID.randomUUID());
        item.setProductName("Product A");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("10.00"));
        item.setLineTotal(new BigDecimal("-10.00"));
        
        // When
        Set<ConstraintViolation<OrderItem>> violations = validator.validate(item);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("lineTotal")));
    }
}