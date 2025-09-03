package com.promoquoter.promotion;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory class that creates appropriate PromotionRule instances based on promotion definitions.
 * Uses the Factory pattern to instantiate rules from persisted promotion data.
 */
@Component
public class PromotionRuleFactory {

    private final Map<PromotionType, PromotionRule> ruleMap;

    /**
     * Constructor that builds a map of promotion types to their corresponding rule implementations.
     * This allows for easy extension when new promotion types are added.
     * 
     * @param promotionRules List of all available promotion rule implementations
     */
    @Autowired
    public PromotionRuleFactory(List<PromotionRule> promotionRules) {
        // Create a map of promotion types to rules for fast lookup
        // If there are duplicate types, the last one wins
        this.ruleMap = promotionRules.stream()
                .filter(rule -> getSupportedPromotionType(rule) != null)
                .collect(Collectors.toMap(
                        this::getSupportedPromotionType,
                        Function.identity(),
                        (existing, replacement) -> replacement // Keep the last rule for duplicate types
                ));
    }

    /**
     * Create a promotion rule instance for the given promotion.
     * Returns the appropriate rule implementation based on the promotion type.
     * 
     * @param promotion The promotion definition
     * @return The corresponding PromotionRule implementation, or null if no rule exists for the type
     */
    public PromotionRule createRule(Promotion promotion) {
        if (promotion == null || promotion.getType() == null) {
            return null;
        }

        return ruleMap.get(promotion.getType());
    }

    /**
     * Get all available promotion rules.
     * Useful for testing or administrative purposes.
     * 
     * @return List of all registered promotion rules
     */
    public List<PromotionRule> getAllRules() {
        return List.copyOf(ruleMap.values());
    }

    /**
     * Check if a rule exists for the given promotion type.
     * 
     * @param promotionType The promotion type to check
     * @return true if a rule exists for this type, false otherwise
     */
    public boolean hasRuleForType(PromotionType promotionType) {
        return ruleMap.containsKey(promotionType);
    }

    /**
     * Determine which promotion type a rule supports by checking its applicability.
     * This method creates test promotions for each type to see which one the rule accepts.
     * 
     * @param rule The promotion rule to analyze
     * @return The PromotionType this rule supports, or null if none found
     */
    private PromotionType getSupportedPromotionType(PromotionRule rule) {
        // Test each promotion type to see which one this rule supports
        for (PromotionType type : PromotionType.values()) {
            Promotion testPromotion = new Promotion();
            testPromotion.setType(type);
            testPromotion.setActive(true);
            
            if (rule.isApplicable(testPromotion)) {
                return type;
            }
        }
        return null;
    }
}