package com.promoquoter.promotion;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Promotion rule that implements "Buy X Get Y" logic for a specific product.
 * For every X items purchased, Y items are given for free.
 * 
 * Expected parameters:
 * - productId: The UUID of the product this promotion applies to (String)
 * - buyQuantity: The number of items that must be purchased (Number, X)
 * - getQuantity: The number of items given for free (Number, Y)
 */
@Component
public class BuyXGetYRule implements PromotionRule {
    
    private static final int PRIORITY = 2; // Lower priority (applied after category discounts)
    
    @Override
    public CartCalculation apply(CartCalculation calculation, Promotion promotion) {
        if (!isApplicable(promotion)) {
            return calculation;
        }
        
        // Extract parameters
        String productIdStr = (String) promotion.getParameters().get("productId");
        Number buyQuantityNum = (Number) promotion.getParameters().get("buyQuantity");
        Number getQuantityNum = (Number) promotion.getParameters().get("getQuantity");
        
        if (productIdStr == null || buyQuantityNum == null || getQuantityNum == null) {
            return calculation; // Invalid parameters, skip this promotion
        }
        
        UUID targetProductId;
        try {
            targetProductId = UUID.fromString(productIdStr);
        } catch (IllegalArgumentException e) {
            return calculation; // Invalid UUID, skip this promotion
        }
        
        int buyQuantity = buyQuantityNum.intValue();
        int getQuantity = getQuantityNum.intValue();
        
        if (buyQuantity <= 0 || getQuantity <= 0) {
            return calculation; // Invalid quantities, skip this promotion
        }
        
        // Find the matching product line item
        CartCalculation.LineItem targetItem = null;
        for (CartCalculation.LineItem item : calculation.getItems()) {
            if (item.getProductId().equals(targetProductId)) {
                targetItem = item;
                break;
            }
        }
        
        if (targetItem == null || targetItem.getQuantity() < buyQuantity) {
            return calculation; // Product not found or insufficient quantity
        }
        
        // Calculate how many free items can be given
        int eligibleSets = targetItem.getQuantity() / buyQuantity;
        int freeItems = eligibleSets * getQuantity;
        
        if (freeItems <= 0) {
            return calculation; // No free items to give
        }
        
        // Calculate discount (price of free items)
        BigDecimal freeItemDiscount = targetItem.getUnitPrice()
                .multiply(BigDecimal.valueOf(freeItems))
                .setScale(2, RoundingMode.HALF_UP);
        
        // Apply the discount
        targetItem.applyDiscount(freeItemDiscount);
        
        // Record the applied promotion
        String productName = targetItem.getProductName();
        String description = String.format("Buy %d Get %d Free - %s", buyQuantity, getQuantity, productName);
        CartCalculation.AppliedPromotion appliedPromotion = new CartCalculation.AppliedPromotion(
                promotion.getType().name(),
                description,
                freeItemDiscount
        );
        calculation.addAppliedPromotion(appliedPromotion);
        
        return calculation;
    }
    
    @Override
    public boolean isApplicable(Promotion promotion) {
        return promotion != null && 
               promotion.getType() == PromotionType.BUY_X_GET_Y &&
               promotion.getActive() != null && 
               promotion.getActive();
    }
    
    @Override
    public int getPriority() {
        return PRIORITY;
    }
}