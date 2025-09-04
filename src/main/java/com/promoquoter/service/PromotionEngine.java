package com.promoquoter.service;

import com.promoquoter.entity.Promotion;
import com.promoquoter.promotion.CartCalculation;
import com.promoquoter.promotion.PromotionRule;
import com.promoquoter.promotion.PromotionRuleFactory;
import com.promoquoter.repository.PromotionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service that orchestrates the application of promotion rules using Chain of Responsibility pattern.
 * Loads active promotions and applies them in priority order through a pipeline of promotion rules.
 */
@Service
public class PromotionEngine {

    private final PromotionRepository promotionRepository;
    private final PromotionRuleFactory ruleFactory;

    @Autowired
    public PromotionEngine(PromotionRepository promotionRepository, PromotionRuleFactory ruleFactory) {
        this.promotionRepository = promotionRepository;
        this.ruleFactory = ruleFactory;
    }

    /**
     * Apply all active promotions to the cart calculation in priority order.
     * Uses Chain of Responsibility pattern where each rule processes the calculation
     * and passes it to the next rule in the chain.
     * For BuyXGetY promotions on the same product, only the best one is applied.
     * 
     * @param calculation The initial cart calculation
     * @return The cart calculation with all applicable promotions applied
     */
    public CartCalculation applyPromotions(CartCalculation calculation) {
        if (calculation == null) {
            throw new IllegalArgumentException("Cart calculation cannot be null");
        }

        // Load active promotions ordered by priority (lower number = higher priority)
        List<Promotion> activePromotions = loadActivePromotions();
        
        // Group BuyXGetY promotions by product to find the best one for each product
        // But allow category promotions to stack sequentially
        java.util.Map<java.util.UUID, java.util.List<Promotion>> buyXGetYPromotionsByProduct = new java.util.HashMap<>();
        java.util.List<Promotion> categoryPromotions = new java.util.ArrayList<>();
        
        for (Promotion promotion : activePromotions) {
            if (promotion.getType() == com.promoquoter.entity.PromotionType.BUY_X_GET_Y) {
                String productIdStr = (String) promotion.getParameters().get("productId");
                if (productIdStr != null) {
                    try {
                        java.util.UUID productId = java.util.UUID.fromString(productIdStr);
                        buyXGetYPromotionsByProduct.computeIfAbsent(productId, k -> new java.util.ArrayList<>()).add(promotion);
                    } catch (IllegalArgumentException e) {
                        // Invalid UUID, skip
                    }
                }
            } else if (promotion.getType() == com.promoquoter.entity.PromotionType.PERCENT_OFF_CATEGORY) {
                // Category promotions are applied sequentially in priority order
                categoryPromotions.add(promotion);
            }
        }
        
        // Find the best BuyXGetY promotion for each product
        java.util.Map<java.util.UUID, Promotion> bestBuyXGetYPromotions = new java.util.HashMap<>();
        for (java.util.Map.Entry<java.util.UUID, java.util.List<Promotion>> entry : buyXGetYPromotionsByProduct.entrySet()) {
            java.util.UUID productId = entry.getKey();
            java.util.List<Promotion> promotions = entry.getValue();
            
            // Find the line item for this product to calculate potential discounts
            CartCalculation.LineItem targetItem = null;
            for (CartCalculation.LineItem item : calculation.getItems()) {
                if (item.getProductId().equals(productId)) {
                    targetItem = item;
                    break;
                }
            }
            
            if (targetItem != null) {
                Promotion bestPromotion = null;
                java.math.BigDecimal bestDiscount = java.math.BigDecimal.ZERO;
                
                for (Promotion promotion : promotions) {
                    java.math.BigDecimal potentialDiscount = calculateBuyXGetYDiscount(targetItem, promotion);
                    if (potentialDiscount.compareTo(java.math.BigDecimal.ZERO) > 0) {
                        // For BuyXGetY promotions, prefer the one with higher buy quantity requirement
                        // This typically represents a better deal structure
                        Number buyQuantityNum = (Number) promotion.getParameters().get("buyQuantity");
                        if (buyQuantityNum != null) {
                            int buyQuantity = buyQuantityNum.intValue();
                            Number bestBuyQuantityNum = bestPromotion != null ? 
                                (Number) bestPromotion.getParameters().get("buyQuantity") : null;
                            int bestBuyQuantity = bestBuyQuantityNum != null ? bestBuyQuantityNum.intValue() : 0;
                            
                            if (bestPromotion == null || buyQuantity > bestBuyQuantity) {
                                bestDiscount = potentialDiscount;
                                bestPromotion = promotion;
                            }
                        }
                    }
                }
                
                if (bestPromotion != null) {
                    bestBuyXGetYPromotions.put(productId, bestPromotion);
                }
            }
        }
        
        // Apply category promotions sequentially in priority order
        CartCalculation result = calculation;
        for (Promotion promotion : categoryPromotions) {
            PromotionRule rule = ruleFactory.createRule(promotion);
            if (rule != null && rule.isApplicable(promotion)) {
                result = rule.apply(result, promotion);
            }
        }
        
        // Apply the best BuyXGetY promotion for each product
        for (Promotion promotion : bestBuyXGetYPromotions.values()) {
            PromotionRule rule = ruleFactory.createRule(promotion);
            if (rule != null && rule.isApplicable(promotion)) {
                result = rule.apply(result, promotion);
            }
        }
        
        return result;
    }

    /**
     * Load all active promotions ordered by priority.
     * Higher priority promotions are applied first.
     * 
     * @return List of active promotions in priority order
     */
    public List<Promotion> loadActivePromotions() {
        return promotionRepository.findActivePromotionsByPriority();
    }

    /**
     * Calculate the potential discount for a BuyXGetY promotion on a specific line item.
     * 
     * @param lineItem The line item to calculate discount for
     * @param promotion The BuyXGetY promotion
     * @return The potential discount amount
     */
    private java.math.BigDecimal calculateBuyXGetYDiscount(CartCalculation.LineItem lineItem, Promotion promotion) {
        Number buyQuantityNum = (Number) promotion.getParameters().get("buyQuantity");
        Number getQuantityNum = (Number) promotion.getParameters().get("getQuantity");
        
        if (buyQuantityNum == null || getQuantityNum == null) {
            return java.math.BigDecimal.ZERO;
        }
        
        int buyQuantity = buyQuantityNum.intValue();
        int getQuantity = getQuantityNum.intValue();
        
        if (buyQuantity <= 0 || getQuantity <= 0 || lineItem.getQuantity() < buyQuantity) {
            return java.math.BigDecimal.ZERO;
        }
        
        // Calculate how many free items can be given
        int eligibleSets = lineItem.getQuantity() / buyQuantity;
        int freeItems = eligibleSets * getQuantity;
        
        if (freeItems <= 0) {
            return java.math.BigDecimal.ZERO;
        }
        
        // Calculate discount (price of free items)
        return lineItem.getUnitPrice()
                .multiply(java.math.BigDecimal.valueOf(freeItems))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Apply a specific list of promotions to the cart calculation.
     * Useful for testing or when you want to apply a subset of promotions.
     * 
     * @param calculation The cart calculation to process
     * @param promotions The specific promotions to apply
     * @return The cart calculation with specified promotions applied
     */
    public CartCalculation applySpecificPromotions(CartCalculation calculation, List<Promotion> promotions) {
        if (calculation == null) {
            throw new IllegalArgumentException("Cart calculation cannot be null");
        }
        
        if (promotions == null || promotions.isEmpty()) {
            return calculation;
        }

        CartCalculation result = calculation;
        for (Promotion promotion : promotions) {
            if (promotion.getActive()) {
                PromotionRule rule = ruleFactory.createRule(promotion);
                if (rule != null && rule.isApplicable(promotion)) {
                    result = rule.apply(result, promotion);
                }
            }
        }
        
        return result;
    }
}