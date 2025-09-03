package com.promoquoter.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IdempotencyKeyTest {
    
    private Validator validator;
    
    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }
    
    @Test
    void testValidIdempotencyKey() {
        // Given
        IdempotencyKey key = new IdempotencyKey("test-key-123", UUID.randomUUID());
        
        // When
        Set<ConstraintViolation<IdempotencyKey>> violations = validator.validate(key);
        
        // Then
        assertTrue(violations.isEmpty());
        assertNotNull(key.getCreatedAt());
        assertNotNull(key.getExpiresAt());
        assertTrue(key.getExpiresAt().isAfter(key.getCreatedAt()));
    }
    
    @Test
    void testIdempotencyKeyWithNullKeyValue() {
        // Given
        IdempotencyKey key = new IdempotencyKey();
        key.setKeyValue(null);
        key.setOrderId(UUID.randomUUID());
        
        // When
        Set<ConstraintViolation<IdempotencyKey>> violations = validator.validate(key);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("keyValue")));
    }
    
    @Test
    void testIdempotencyKeyWithBlankKeyValue() {
        // Given
        IdempotencyKey key = new IdempotencyKey();
        key.setKeyValue("   ");
        key.setOrderId(UUID.randomUUID());
        
        // When
        Set<ConstraintViolation<IdempotencyKey>> violations = validator.validate(key);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("keyValue")));
    }
    
    @Test
    void testIdempotencyKeyWithEmptyKeyValue() {
        // Given
        IdempotencyKey key = new IdempotencyKey();
        key.setKeyValue("");
        key.setOrderId(UUID.randomUUID());
        
        // When
        Set<ConstraintViolation<IdempotencyKey>> violations = validator.validate(key);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("keyValue")));
    }
    
    @Test
    void testIdempotencyKeyWithNullOrderId() {
        // Given
        IdempotencyKey key = new IdempotencyKey();
        key.setKeyValue("test-key-123");
        key.setOrderId(null);
        
        // When
        Set<ConstraintViolation<IdempotencyKey>> violations = validator.validate(key);
        
        // Then
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("orderId")));
    }
    
    @Test
    void testCreatedAtAutoSet() {
        // Given
        LocalDateTime before = LocalDateTime.now();
        
        // When
        IdempotencyKey key = new IdempotencyKey();
        
        // Then
        LocalDateTime after = LocalDateTime.now();
        assertNotNull(key.getCreatedAt());
        assertTrue(key.getCreatedAt().isAfter(before) || key.getCreatedAt().isEqual(before));
        assertTrue(key.getCreatedAt().isBefore(after) || key.getCreatedAt().isEqual(after));
    }
    
    @Test
    void testExpiresAtAutoSet() {
        // Given
        LocalDateTime before = LocalDateTime.now().plusHours(24);
        
        // When
        IdempotencyKey key = new IdempotencyKey();
        
        // Then
        LocalDateTime after = LocalDateTime.now().plusHours(24);
        assertNotNull(key.getExpiresAt());
        assertTrue(key.getExpiresAt().isAfter(before) || key.getExpiresAt().isEqual(before));
        assertTrue(key.getExpiresAt().isBefore(after) || key.getExpiresAt().isEqual(after));
    }
    
    @Test
    void testIsExpiredWhenNotExpired() {
        // Given
        IdempotencyKey key = new IdempotencyKey();
        key.setExpiresAt(LocalDateTime.now().plusHours(1));
        
        // When & Then
        assertFalse(key.isExpired());
    }
    
    @Test
    void testIsExpiredWhenExpired() {
        // Given
        IdempotencyKey key = new IdempotencyKey();
        key.setExpiresAt(LocalDateTime.now().minusHours(1));
        
        // When & Then
        assertTrue(key.isExpired());
    }
    
    @Test
    void testConstructorWithParameters() {
        // Given
        String keyValue = "test-key-456";
        UUID orderId = UUID.randomUUID();
        
        // When
        IdempotencyKey key = new IdempotencyKey(keyValue, orderId);
        
        // Then
        assertEquals(keyValue, key.getKeyValue());
        assertEquals(orderId, key.getOrderId());
        assertNotNull(key.getCreatedAt());
        assertNotNull(key.getExpiresAt());
    }
}