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
     * 
     * @param calculation The initial cart calculation
     * @return The cart calculation with all applicable promotions applied
     */
    public CartCalculation applyPromotions(CartCalculation calculation) {
        if (calculation == null) {
            throw new IllegalArgumentException("Cart calculation cannot be null");
        }

        // Load active promotions ordered by priority (higher priority first)
        List<Promotion> activePromotions = loadActivePromotions();
        
        // Apply each promotion through the rule pipeline
        CartCalculation result = calculation;
        for (Promotion promotion : activePromotions) {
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
            if (promotion.getActive() != null && promotion.getActive()) {
                PromotionRule rule = ruleFactory.createRule(promotion);
                if (rule != null && rule.isApplicable(promotion)) {
                    result = rule.apply(result, promotion);
                }
            }
        }
        
        return result;
    }
}