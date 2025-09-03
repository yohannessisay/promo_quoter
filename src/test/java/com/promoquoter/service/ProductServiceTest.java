package com.promoquoter.service;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.repository.ProductRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private Validator validator;

    @InjectMocks
    private ProductService productService;

    private Product validProduct;

    @BeforeEach
    void setUp() {
        validProduct = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                 new BigDecimal("99.99"), 10);
    }

    @Test
    void createProduct_WithValidProduct_ShouldReturnCreatedProduct() {
        // Given
        Product savedProduct = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                         new BigDecimal("99.99"), 10);
        savedProduct.setId(UUID.randomUUID());
        
        when(validator.validate(any(Product.class))).thenReturn(Collections.emptySet());
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        // When
        Product result = productService.createProduct(validProduct);

        // Then
        assertNotNull(result);
        assertEquals(savedProduct.getId(), result.getId());
        assertEquals("Test Product", result.getName());
        assertEquals(ProductCategory.ELECTRONICS, result.getCategory());
        assertEquals(new BigDecimal("99.99"), result.getPrice());
        assertEquals(10, result.getStock());
        
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, times(1)).save(validProduct);
    }

    @Test
    void createProduct_WithProductIdProvided_ShouldThrowIllegalArgumentException() {
        // Given
        validProduct.setId(UUID.randomUUID());

        // When & Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
            () -> productService.createProduct(validProduct));
        
        assertEquals("Product ID should not be provided for new products", exception.getMessage());
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_WithNullName_ShouldThrowConstraintViolationException() {
        // Given
        validProduct.setName(null);
        ConstraintViolation<Product> violation = mock(ConstraintViolation.class);
        Set<ConstraintViolation<Product>> violations = Set.of(violation);
        when(validator.validate(any(Product.class))).thenReturn(violations);

        // When & Then
        assertThrows(ConstraintViolationException.class, 
            () -> productService.createProduct(validProduct));
        
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_WithBlankName_ShouldThrowConstraintViolationException() {
        // Given
        validProduct.setName("");
        ConstraintViolation<Product> violation = mock(ConstraintViolation.class);
        Set<ConstraintViolation<Product>> violations = Set.of(violation);
        when(validator.validate(any(Product.class))).thenReturn(violations);

        // When & Then
        assertThrows(ConstraintViolationException.class, 
            () -> productService.createProduct(validProduct));
        
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_WithNullCategory_ShouldThrowConstraintViolationException() {
        // Given
        validProduct.setCategory(null);
        ConstraintViolation<Product> violation = mock(ConstraintViolation.class);
        Set<ConstraintViolation<Product>> violations = Set.of(violation);
        when(validator.validate(any(Product.class))).thenReturn(violations);

        // When & Then
        assertThrows(ConstraintViolationException.class, 
            () -> productService.createProduct(validProduct));
        
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_WithNegativePrice_ShouldThrowConstraintViolationException() {
        // Given
        validProduct.setPrice(new BigDecimal("-1.00"));
        ConstraintViolation<Product> violation = mock(ConstraintViolation.class);
        Set<ConstraintViolation<Product>> violations = Set.of(violation);
        when(validator.validate(any(Product.class))).thenReturn(violations);

        // When & Then
        assertThrows(ConstraintViolationException.class, 
            () -> productService.createProduct(validProduct));
        
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_WithNegativeStock_ShouldThrowConstraintViolationException() {
        // Given
        validProduct.setStock(-1);
        ConstraintViolation<Product> violation = mock(ConstraintViolation.class);
        Set<ConstraintViolation<Product>> violations = Set.of(violation);
        when(validator.validate(any(Product.class))).thenReturn(violations);

        // When & Then
        assertThrows(ConstraintViolationException.class, 
            () -> productService.createProduct(validProduct));
        
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_WithZeroPrice_ShouldSucceed() {
        // Given
        validProduct.setPrice(new BigDecimal("0.00"));
        Product savedProduct = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                         new BigDecimal("0.00"), 10);
        savedProduct.setId(UUID.randomUUID());
        
        when(validator.validate(any(Product.class))).thenReturn(Collections.emptySet());
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        // When
        Product result = productService.createProduct(validProduct);

        // Then
        assertNotNull(result);
        assertEquals(new BigDecimal("0.00"), result.getPrice());
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, times(1)).save(validProduct);
    }

    @Test
    void createProduct_WithZeroStock_ShouldSucceed() {
        // Given
        validProduct.setStock(0);
        Product savedProduct = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                         new BigDecimal("99.99"), 0);
        savedProduct.setId(UUID.randomUUID());
        
        when(validator.validate(any(Product.class))).thenReturn(Collections.emptySet());
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        // When
        Product result = productService.createProduct(validProduct);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getStock());
        verify(validator, times(1)).validate(validProduct);
        verify(productRepository, times(1)).save(validProduct);
    }
}