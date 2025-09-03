package com.promoquoter.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
    
    private Validator validator;
    
    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }
    
    @Test
    void testValidOrder() {
        // Given
        List<OrderItem> items = new ArrayList<>();
        items.add(new OrderItem(UUID.randomUUID(), "Product A", 2, new BigDecimal("10.00"), new BigDecimal("20.00")));
        
        Order order = new Order(new BigDecimal("20.00"), items);
        
        // When
        Set<ConstraintViolation<Order>> violations = validator.validate(order);
        
        // Then
        assertTrue(violations.isEmpty());
        assertNotNull(order.getCreatedAt());
        assertEquals(new BigDecimal("20.00"), order.getTotalPrice());
        assertEquals(1, order.getItems().size());
        assertEquals(order, order.getItems().get(0).getOrder());
    }
    
    @Test
    void testOrderWithNullTotalPrice() {
        // Given
        Order order = new Order();
        order.setTotalPrice(null);
        
        // When
        Set<ConstraintViolation<Order>> violations = validator.validate(order);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("totalPrice")));
    }
    
    @Test
    void testOrderWithNegativeTotalPrice() {
        // Given
        Order order = new Order();
        order.setTotalPrice(new BigDecimal("-10.00"));
        
        // When
        Set<ConstraintViolation<Order>> violations = validator.validate(order);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("totalPrice")));
    }
    
    @Test
    void testOrderWithZeroTotalPrice() {
        // Given
        Order order = new Order();
        order.setTotalPrice(BigDecimal.ZERO);
        
        // When
        Set<ConstraintViolation<Order>> violations = validator.validate(order);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("totalPrice")));
    }
    
    @Test
    void testOrderCreatedAtAutoSet() {
        // Given
        LocalDateTime before = LocalDateTime.now();
        
        // When
        Order order = new Order();
        
        // Then
        LocalDateTime after = LocalDateTime.now();
        assertNotNull(order.getCreatedAt());
        assertTrue(order.getCreatedAt().isAfter(before) || order.getCreatedAt().isEqual(before));
        assertTrue(order.getCreatedAt().isBefore(after) || order.getCreatedAt().isEqual(after));
    }
    
    @Test
    void testOrderItemsRelationship() {
        // Given
        List<OrderItem> items = new ArrayList<>();
        OrderItem item1 = new OrderItem(UUID.randomUUID(), "Product A", 1, new BigDecimal("10.00"), new BigDecimal("10.00"));
        OrderItem item2 = new OrderItem(UUID.randomUUID(), "Product B", 2, new BigDecimal("15.00"), new BigDecimal("30.00"));
        items.add(item1);
        items.add(item2);
        
        // When
        Order order = new Order(new BigDecimal("40.00"), items);
        
        // Then
        assertEquals(2, order.getItems().size());
        assertEquals(order, item1.getOrder());
        assertEquals(order, item2.getOrder());
    }
    
    @Test
    void testSetItemsUpdatesRelationship() {
        // Given
        Order order = new Order();
        List<OrderItem> items = new ArrayList<>();
        OrderItem item = new OrderItem(UUID.randomUUID(), "Product A", 1, new BigDecimal("10.00"), new BigDecimal("10.00"));
        items.add(item);
        
        // When
        order.setItems(items);
        
        // Then
        assertEquals(order, item.getOrder());
    }
}