package com.promoquoter.service;

import com.promoquoter.entity.Product;
import com.promoquoter.repository.ProductRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Service class for managing product operations including creation and validation.
 */
@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final Validator validator;

    @Autowired
    public ProductService(ProductRepository productRepository, Validator validator) {
        this.productRepository = productRepository;
        this.validator = validator;
    }

    /**
     * Creates a new product with validation.
     *
     * @param product the product to create
     * @return the created product with generated ID
     * @throws jakarta.validation.ConstraintViolationException if validation fails
     */
    public Product createProduct(Product product) {
        // Validate the product using Bean Validation
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        
        // Additional business validation can be added here
        validateProductBusinessRules(product);
        
        return productRepository.save(product);
    }

    /**
     * Validates business rules for product creation.
     *
     * @param product the product to validate
     * @throws IllegalArgumentException if business rules are violated
     */
    private void validateProductBusinessRules(Product product) {
        // Ensure ID is null for new products (will be generated)
        if (product.getId() != null) {
            throw new IllegalArgumentException("Product ID should not be provided for new products");
        }
        
        // Additional business validation can be added here
        // For example: checking for duplicate product names, category-specific rules, etc.
    }
}