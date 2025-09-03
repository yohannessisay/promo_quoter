package com.promoquoter.promotion;

import com.promoquoter.entity.Promotion;

/**
 * Strategy interface for promotion rules.
 * Each promotion rule implements specific discount logic that can be applied to cart calculations.
 */
public interface PromotionRule {
    
    /**
     * Apply the promotion rule to the cart calculation.
     * 
     * @param calculation The current cart calculation state
     * @param promotion The promotion definition with parameters
     * @return Updated cart calculation with promotion applied
     */
    CartCalculation apply(CartCalculation calculation, Promotion promotion);
    
    /**
     * Check if this rule is applicable to the given promotion.
     * 
     * @param promotion The promotion to check
     * @return true if this rule can handle the promotion type
     */
    boolean isApplicable(Promotion promotion);
    
    /**
     * Get the priority of this rule for ordering.
     * Lower numbers indicate higher priority (applied first).
     * 
     * @return The priority value
     */
    int getPriority();
}