package com.promoquoter.promotion;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.entity.ProductCategory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Promotion rule that applies a percentage discount to all items in a specific category.
 * 
 * Expected parameters:
 * - category: The product category to apply discount to (String)
 * - discountPercentage: The percentage discount to apply (Number, e.g., 10 for 10%)
 */
@Component
public class PercentOffCategoryRule implements PromotionRule {
    
    private static final int PRIORITY = 1; // Higher priority (applied before BuyXGetY)
    
    @Override
    public CartCalculation apply(CartCalculation calculation, Promotion promotion) {
        if (!isApplicable(promotion)) {
            return calculation;
        }
        
        // Extract parameters
        String categoryStr = (String) promotion.getParameters().get("category");
        Number discountPercentageNum = (Number) promotion.getParameters().get("discountPercentage");
        
        if (categoryStr == null || discountPercentageNum == null) {
            return calculation; // Invalid parameters, skip this promotion
        }
        
        ProductCategory targetCategory;
        try {
            targetCategory = ProductCategory.valueOf(categoryStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return calculation; // Invalid category, skip this promotion
        }
        
        BigDecimal discountPercentage = BigDecimal.valueOf(discountPercentageNum.doubleValue());
        
        // Validate percentage is positive (allow percentages over 100)
        if (discountPercentage.compareTo(BigDecimal.ZERO) <= 0) {
            return calculation; // Invalid percentage, skip this promotion
        }
        
        BigDecimal discountMultiplier = discountPercentage.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal totalDiscountApplied = BigDecimal.ZERO;
        
        // Apply discount to matching items
        for (CartCalculation.LineItem item : calculation.getItems()) {
            if (item.getProduct() != null && item.getProduct().getCategory() == targetCategory) {
                // Calculate discount based on current effective price (after previous discounts)
                BigDecimal currentPrice = item.getFinalLineTotal();
                BigDecimal lineDiscount = currentPrice.multiply(discountMultiplier).setScale(2, RoundingMode.HALF_UP);
                item.applyDiscount(lineDiscount);
                totalDiscountApplied = totalDiscountApplied.add(lineDiscount);
            }
        }
        
        // Record the applied promotion if any discount was applied
        if (totalDiscountApplied.compareTo(BigDecimal.ZERO) > 0) {
            String description = String.format("%.0f%% off %s", discountPercentage, categoryStr);
            CartCalculation.AppliedPromotion appliedPromotion = new CartCalculation.AppliedPromotion(
                    promotion.getType().name(),
                    description,
                    totalDiscountApplied
            );
            calculation.addAppliedPromotion(appliedPromotion);
        }
        
        return calculation;
    }
    
    @Override
    public boolean isApplicable(Promotion promotion) {
        return promotion != null && 
               promotion.getType() == PromotionType.PERCENT_OFF_CATEGORY &&
               promotion.getActive();
    }
    
    @Override
    public int getPriority() {
        return PRIORITY;
    }
}