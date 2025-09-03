package com.promoquoter.service;

import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.entity.Product;
import com.promoquoter.exception.ProductNotFoundException;
import com.promoquoter.promotion.CartCalculation;
import com.promoquoter.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service for handling cart operations including quote calculations.
 * Integrates with ProductService for product validation and PromotionEngine for discount application.
 */
@Service
@Transactional(readOnly = true)
public class CartService {

    private final ProductRepository productRepository;
    private final PromotionEngine promotionEngine;

    @Autowired
    public CartService(ProductRepository productRepository, PromotionEngine promotionEngine) {
        this.productRepository = productRepository;
        this.promotionEngine = promotionEngine;
    }

    /**
     * Calculate a quote for the given cart request.
     * Validates products, calculates pricing, applies promotions, and builds response.
     * 
     * @param cartRequest The cart request containing items to quote
     * @return CartResponse with itemized pricing and applied promotions
     * @throws ProductNotFoundException if any product in the cart is not found
     * @throws IllegalArgumentException if cart request is invalid
     */
    public CartResponse calculateQuote(CartRequest cartRequest) {
        if (cartRequest == null) {
            throw new IllegalArgumentException("Cart request cannot be null");
        }
        
        if (cartRequest.getItems() == null || cartRequest.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cart items cannot be null or empty");
        }

        // Build initial cart calculation from request
        CartCalculation calculation = buildCartCalculation(cartRequest);
        
        // Apply promotions through the promotion engine
        CartCalculation finalCalculation = promotionEngine.applyPromotions(calculation);
        
        // Build and return the response
        return buildCartResponse(finalCalculation);
    }

    /**
     * Build the initial cart calculation from the request.
     * Validates products exist and creates line items with pricing.
     */
    private CartCalculation buildCartCalculation(CartRequest cartRequest) {
        List<CartCalculation.LineItem> lineItems = new ArrayList<>();
        
        for (CartRequest.CartItem requestItem : cartRequest.getItems()) {
            // Validate and get product
            Product product = validateAndGetProduct(requestItem.getProductId());
            
            // Create line item
            CartCalculation.LineItem lineItem = new CartCalculation.LineItem(
                product.getId(),
                product.getName(),
                requestItem.getQty(),
                product.getPrice(),
                product
            );
            
            lineItems.add(lineItem);
        }
        
        return new CartCalculation(lineItems);
    }

    /**
     * Validate that a product exists and return it.
     */
    private Product validateAndGetProduct(UUID productId) {
        return productRepository.findById(productId)
            .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    /**
     * Build the cart response from the final calculation.
     */
    private CartResponse buildCartResponse(CartCalculation calculation) {
        // Convert line items
        List<CartResponse.CartLineItem> responseItems = new ArrayList<>();
        for (CartCalculation.LineItem item : calculation.getItems()) {
            CartResponse.CartLineItem responseItem = new CartResponse.CartLineItem(
                item.getProductId(),
                item.getProductName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal(),
                item.getDiscountApplied(),
                item.getFinalLineTotal()
            );
            responseItems.add(responseItem);
        }
        
        // Convert applied promotions
        List<CartResponse.AppliedPromotionDto> appliedPromotions = new ArrayList<>();
        for (CartCalculation.AppliedPromotion promotion : calculation.getAppliedPromotions()) {
            CartResponse.AppliedPromotionDto promotionDto = new CartResponse.AppliedPromotionDto(
                promotion.getType(),
                promotion.getDescription(),
                promotion.getDiscountAmount()
            );
            appliedPromotions.add(promotionDto);
        }
        
        return new CartResponse(
            responseItems,
            calculation.getSubtotal(),
            calculation.getTotalDiscount(),
            calculation.getFinalTotal(),
            appliedPromotions
        );
    }
}