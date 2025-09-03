package com.promoquoter.service;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.repository.PromotionRepository;
import com.promoquoter.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Service for managing promotions with parameter validation
 */
@Service
@Transactional
public class PromotionService {

    private final PromotionRepository promotionRepository;
    private final ProductRepository productRepository;

    @Autowired
    public PromotionService(PromotionRepository promotionRepository, ProductRepository productRepository) {
        this.promotionRepository = promotionRepository;
        this.productRepository = productRepository;
    }

    /**
     * Create a new promotion with parameter validation
     */
    public Promotion createPromotion(PromotionType type, Map<String, Object> parameters, Boolean active, Integer priority) {
        validatePromotionParameters(type, parameters);
        
        Promotion promotion = new Promotion(type, parameters, active, priority);
        return promotionRepository.save(promotion);
    }

    /**
     * Validate promotion parameters based on type
     */
    private void validatePromotionParameters(PromotionType type, Map<String, Object> parameters) {
        if (parameters == null || parameters.isEmpty()) {
            throw new IllegalArgumentException("Promotion parameters cannot be null or empty");
        }

        switch (type) {
            case PERCENT_OFF_CATEGORY:
                validatePercentOffCategoryParameters(parameters);
                break;
            case BUY_X_GET_Y:
                validateBuyXGetYParameters(parameters);
                break;
            default:
                throw new IllegalArgumentException("Unsupported promotion type: " + type);
        }
    }

    /**
     * Validate parameters for PERCENT_OFF_CATEGORY promotion
     */
    private void validatePercentOffCategoryParameters(Map<String, Object> parameters) {
        // Validate category parameter
        Object categoryObj = parameters.get("category");
        if (categoryObj == null) {
            throw new IllegalArgumentException("Category parameter is required for PERCENT_OFF_CATEGORY promotion");
        }
        
        String categoryStr = categoryObj.toString();
        try {
            ProductCategory.valueOf(categoryStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid category: " + categoryStr + ". Must be one of: " + 
                java.util.Arrays.toString(ProductCategory.values()));
        }

        // Validate percentage parameter
        Object percentageObj = parameters.get("percentage");
        if (percentageObj == null) {
            throw new IllegalArgumentException("Percentage parameter is required for PERCENT_OFF_CATEGORY promotion");
        }

        BigDecimal percentage;
        try {
            if (percentageObj instanceof Number) {
                percentage = new BigDecimal(percentageObj.toString());
            } else {
                percentage = new BigDecimal(percentageObj.toString());
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid percentage format: " + percentageObj);
        }

        if (percentage.compareTo(BigDecimal.ZERO) <= 0 || percentage.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100, got: " + percentage);
        }
    }

    /**
     * Validate parameters for BUY_X_GET_Y promotion
     */
    private void validateBuyXGetYParameters(Map<String, Object> parameters) {
        // Validate productId parameter
        Object productIdObj = parameters.get("productId");
        if (productIdObj == null) {
            throw new IllegalArgumentException("ProductId parameter is required for BUY_X_GET_Y promotion");
        }

        UUID productId;
        try {
            productId = UUID.fromString(productIdObj.toString());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid productId format: " + productIdObj);
        }

        // Check if product exists
        if (!productRepository.existsById(productId)) {
            throw new IllegalArgumentException("Product with id " + productId + " does not exist");
        }

        // Validate buyQuantity parameter
        Object buyQuantityObj = parameters.get("buyQuantity");
        if (buyQuantityObj == null) {
            throw new IllegalArgumentException("BuyQuantity parameter is required for BUY_X_GET_Y promotion");
        }

        Integer buyQuantity;
        try {
            buyQuantity = Integer.valueOf(buyQuantityObj.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid buyQuantity format: " + buyQuantityObj);
        }

        if (buyQuantity <= 0) {
            throw new IllegalArgumentException("BuyQuantity must be positive, got: " + buyQuantity);
        }

        // Validate getQuantity parameter
        Object getQuantityObj = parameters.get("getQuantity");
        if (getQuantityObj == null) {
            throw new IllegalArgumentException("GetQuantity parameter is required for BUY_X_GET_Y promotion");
        }

        Integer getQuantity;
        try {
            getQuantity = Integer.valueOf(getQuantityObj.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid getQuantity format: " + getQuantityObj);
        }

        if (getQuantity <= 0) {
            throw new IllegalArgumentException("GetQuantity must be positive, got: " + getQuantity);
        }
    }
}