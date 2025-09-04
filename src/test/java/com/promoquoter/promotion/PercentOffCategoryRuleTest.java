package com.promoquoter.promotion;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PercentOffCategoryRuleTest {
    
    private PercentOffCategoryRule rule;
    private Product electronicsProduct;
    private Product clothingProduct;
    private CartCalculation calculation;
    
    @BeforeEach
    void setUp() {
        rule = new PercentOffCategoryRule();
        
        // Create test products
        electronicsProduct = new Product("Laptop", ProductCategory.ELECTRONICS, new BigDecimal("1000.00"), 10);
        electronicsProduct.setId(UUID.randomUUID());
        
        clothingProduct = new Product("T-Shirt", ProductCategory.CLOTHING, new BigDecimal("25.00"), 20);
        clothingProduct.setId(UUID.randomUUID());
        
        // Create cart calculation with test items
        CartCalculation.LineItem electronicsItem = new CartCalculation.LineItem(
                electronicsProduct.getId(), 
                electronicsProduct.getName(), 
                2, 
                electronicsProduct.getPrice(),
                electronicsProduct
        );
        
        CartCalculation.LineItem clothingItem = new CartCalculation.LineItem(
                clothingProduct.getId(), 
                clothingProduct.getName(), 
                3, 
                clothingProduct.getPrice(),
                clothingProduct
        );
        
        calculation = new CartCalculation(List.of(electronicsItem, clothingItem));
    }
    
    @Test
    void testApplyValidElectronicsDiscount() {
        // Create 10% off electronics promotion
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        parameters.put("discountPercentage", 10);
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // Verify discount was applied to electronics item only
        CartCalculation.LineItem electronicsItem = result.getItems().get(0);
        CartCalculation.LineItem clothingItem = result.getItems().get(1);
        
        assertEquals(new BigDecimal("200.00"), electronicsItem.getDiscountApplied());
        assertEquals(new BigDecimal("1800.00"), electronicsItem.getFinalLineTotal());
        assertEquals(new BigDecimal("0.00"), clothingItem.getDiscountApplied());
        assertEquals(new BigDecimal("75.00"), clothingItem.getFinalLineTotal());
        
        // Verify applied promotion was recorded
        assertEquals(1, result.getAppliedPromotions().size());
        CartCalculation.AppliedPromotion appliedPromotion = result.getAppliedPromotions().get(0);
        assertEquals("PERCENT_OFF_CATEGORY", appliedPromotion.getType());
        assertEquals("10% off ELECTRONICS", appliedPromotion.getDescription());
        assertEquals(new BigDecimal("200.00"), appliedPromotion.getDiscountAmount());
    }
    
    @Test
    void testApplyValidClothingDiscount() {
        // Create 20% off clothing promotion
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "CLOTHING");
        parameters.put("discountPercentage", 20);
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // Verify discount was applied to clothing item only
        CartCalculation.LineItem electronicsItem = result.getItems().get(0);
        CartCalculation.LineItem clothingItem = result.getItems().get(1);
        
        assertEquals(new BigDecimal("0.00"), electronicsItem.getDiscountApplied());
        assertEquals(new BigDecimal("2000.00"), electronicsItem.getFinalLineTotal());
        assertEquals(new BigDecimal("15.00"), clothingItem.getDiscountApplied());
        assertEquals(new BigDecimal("60.00"), clothingItem.getFinalLineTotal());
        
        // Verify applied promotion was recorded
        assertEquals(1, result.getAppliedPromotions().size());
        CartCalculation.AppliedPromotion appliedPromotion = result.getAppliedPromotions().get(0);
        assertEquals("20% off CLOTHING", appliedPromotion.getDescription());
        assertEquals(new BigDecimal("15.00"), appliedPromotion.getDiscountAmount());
    }
    
    @Test
    void testApplyNoMatchingCategory() {
        // Create promotion for category not in cart
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "BOOKS");
        parameters.put("discountPercentage", 15);
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // Verify no discounts were applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // Verify no promotion was recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyInvalidCategory() {
        // Create promotion with invalid category
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "INVALID_CATEGORY");
        parameters.put("discountPercentage", 10);
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // Verify no discounts were applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // Verify no promotion was recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyMissingParameters() {
        // Create promotion with missing parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        // Missing discountPercentage
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // Verify no discounts were applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // Verify no promotion was recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyInvalidPercentage() {
        // Test negative percentage
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        parameters.put("discountPercentage", -5);
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        CartCalculation result = rule.apply(calculation, promotion);
        
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        assertEquals(0, result.getAppliedPromotions().size());
        
        // Test percentage over 100 - should be applied but price floored at 0
        parameters.put("discountPercentage", 150);
        promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        result = rule.apply(calculation, promotion);
        
        // Should apply discount but final price should be floored at 0
        for (CartCalculation.LineItem item : result.getItems()) {
            if (item.getProduct().getCategory() == ProductCategory.ELECTRONICS) {
                assertTrue(item.getDiscountApplied().compareTo(BigDecimal.ZERO) > 0);
                assertEquals(new BigDecimal("0.00"), item.getFinalLineTotal());
            }
        }
        assertEquals(1, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyRoundingBehavior() {
        // Create promotion that will result in rounding
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "CLOTHING");
        parameters.put("discountPercentage", 33.33); // Should result in rounding
        
        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // Verify proper rounding (33.33% of $75.00 = $24.9975, should round to $25.00)
        CartCalculation.LineItem clothingItem = result.getItems().get(1);
        assertEquals(new BigDecimal("25.00"), clothingItem.getDiscountApplied());
    }
    
    @Test
    void testIsApplicable() {
        // Test valid promotion
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        parameters.put("discountPercentage", 10);
        
        Promotion validPromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        assertTrue(rule.isApplicable(validPromotion));
        
        // Test inactive promotion
        Promotion inactivePromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, false, 1);
        assertFalse(rule.isApplicable(inactivePromotion));
        
        // Test wrong type
        Promotion wrongTypePromotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        assertFalse(rule.isApplicable(wrongTypePromotion));
        
        // Test null promotion
        assertFalse(rule.isApplicable(null));
    }
    
    @Test
    void testGetPriority() {
        assertEquals(1, rule.getPriority());
    }
}