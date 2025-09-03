package com.promoquoter.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProductTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testValidProduct() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertTrue(violations.isEmpty(), "Valid product should have no validation errors");
    }

    @Test
    void testProductWithBlankName() {
        Product product = new Product("", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Product name is required", violation.getMessage());
        assertEquals("name", violation.getPropertyPath().toString());
    }

    @Test
    void testProductWithNullName() {
        Product product = new Product(null, ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Product name is required", violation.getMessage());
    }

    @Test
    void testProductWithTooLongName() {
        String longName = "a".repeat(256); // 256 characters, exceeds limit of 255
        Product product = new Product(longName, ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Product name must not exceed 255 characters", violation.getMessage());
    }

    @Test
    void testProductWithNullCategory() {
        Product product = new Product("Test Product", null, 
                                    new BigDecimal("99.99"), 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Product category is required", violation.getMessage());
    }

    @Test
    void testProductWithNullPrice() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    null, 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Product price is required", violation.getMessage());
    }

    @Test
    void testProductWithNegativePrice() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("-10.00"), 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Price must be greater than or equal to 0", violation.getMessage());
    }

    @Test
    void testProductWithZeroPrice() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    BigDecimal.ZERO, 10);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertTrue(violations.isEmpty(), "Zero price should be valid");
    }

    @Test
    void testProductWithTooManyDecimalPlaces() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.999"), 10); // 3 decimal places
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Price must have at most 10 integer digits and 2 decimal places", violation.getMessage());
    }

    @Test
    void testProductWithNullStock() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), null);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Stock quantity is required", violation.getMessage());
    }

    @Test
    void testProductWithNegativeStock() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), -1);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertEquals(1, violations.size());
        ConstraintViolation<Product> violation = violations.iterator().next();
        assertEquals("Stock must be greater than or equal to 0", violation.getMessage());
    }

    @Test
    void testProductWithZeroStock() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 0);
        
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        assertTrue(violations.isEmpty(), "Zero stock should be valid");
    }

    @Test
    void testProductEqualsAndHashCode() {
        Product product1 = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                     new BigDecimal("99.99"), 10);
        Product product2 = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                     new BigDecimal("99.99"), 10);
        
        // Before setting IDs, they should not be equal
        assertNotEquals(product1, product2);
        
        // Set same ID
        product1.setId(java.util.UUID.randomUUID());
        product2.setId(product1.getId());
        
        assertEquals(product1, product2);
        assertEquals(product1.hashCode(), product2.hashCode());
    }

    @Test
    void testProductToString() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 10);
        
        String toString = product.toString();
        
        assertTrue(toString.contains("Test Product"));
        assertTrue(toString.contains("ELECTRONICS"));
        assertTrue(toString.contains("99.99"));
        assertTrue(toString.contains("10"));
    }

    @Test
    void testAllProductCategories() {
        // Test that all enum values can be used
        for (ProductCategory category : ProductCategory.values()) {
            Product product = new Product("Test Product", category, 
                                        new BigDecimal("99.99"), 10);
            
            Set<ConstraintViolation<Product>> violations = validator.validate(product);
            assertTrue(violations.isEmpty(), 
                      "Product with category " + category + " should be valid");
        }
    }

    @Test
    void testVersionFieldInitialization() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                    new BigDecimal("99.99"), 10);
        
        // Version should be null for new entities (JPA will manage it)
        assertNull(product.getVersion());
        
        // Test setter
        product.setVersion(1L);
        assertEquals(1L, product.getVersion());
    }
}