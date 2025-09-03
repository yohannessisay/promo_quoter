package com.promoquoter.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.exception.GlobalExceptionHandler;
import com.promoquoter.service.ProductService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private Product validProduct;
    private Product createdProduct;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        
        objectMapper = new ObjectMapper();
        
        validProduct = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                 new BigDecimal("99.99"), 10);
        
        createdProduct = new Product("Test Product", ProductCategory.ELECTRONICS, 
                                   new BigDecimal("99.99"), 10);
        createdProduct.setId(UUID.randomUUID());
    }

    @Test
    void createProduct_WithValidProduct_ShouldReturnCreatedProduct() throws Exception {
        // Given
        when(productService.createProduct(any(Product.class))).thenReturn(createdProduct);

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(createdProduct.getId().toString()))
                .andExpect(jsonPath("$.name").value("Test Product"))
                .andExpect(jsonPath("$.category").value("ELECTRONICS"))
                .andExpect(jsonPath("$.price").value(99.99))
                .andExpect(jsonPath("$.stock").value(10));

        verify(productService, times(1)).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithInvalidJson_ShouldReturnBadRequest() throws Exception {
        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("invalid json"))
                .andExpect(status().isBadRequest());

        verify(productService, never()).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithMissingName_ShouldReturnBadRequest() throws Exception {
        // Given
        validProduct.setName(null);

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        verify(productService, never()).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithBlankName_ShouldReturnBadRequest() throws Exception {
        // Given
        validProduct.setName("");

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        verify(productService, never()).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithNullCategory_ShouldReturnBadRequest() throws Exception {
        // Given
        validProduct.setCategory(null);

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.category").exists());

        verify(productService, never()).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithNegativePrice_ShouldReturnBadRequest() throws Exception {
        // Given
        validProduct.setPrice(new BigDecimal("-1.00"));

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        verify(productService, never()).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithNegativeStock_ShouldReturnBadRequest() throws Exception {
        // Given
        validProduct.setStock(-1);

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.stock").exists());

        verify(productService, never()).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithServiceException_ShouldReturnBadRequest() throws Exception {
        // Given
        when(productService.createProduct(any(Product.class)))
            .thenThrow(new IllegalArgumentException("Product ID should not be provided for new products"));

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Product ID should not be provided for new products"));

        verify(productService, times(1)).createProduct(any(Product.class));
    }

    @Test
    void createProduct_WithConstraintViolationException_ShouldReturnBadRequest() throws Exception {
        // Given
        ConstraintViolationException exception = mock(ConstraintViolationException.class);
        when(exception.getConstraintViolations()).thenReturn(Set.of());
        when(productService.createProduct(any(Product.class))).thenThrow(exception);

        // When & Then
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validProduct)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"));

        verify(productService, times(1)).createProduct(any(Product.class));
    }
}