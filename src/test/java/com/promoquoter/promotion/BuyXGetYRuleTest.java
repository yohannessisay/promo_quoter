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

class BuyXGetYRuleTest {
    
    private BuyXGetYRule rule;
    private Product targetProduct;
    private Product otherProduct;
    private CartCalculation calculation;
    private UUID targetProductId;
    
    @BeforeEach
    void setUp() {
        rule = new BuyXGetYRule();
        
        // Create test products
        targetProductId = UUID.randomUUID();
        targetProduct = new Product("Energy Drink", ProductCategory.FOOD_BEVERAGE, new BigDecimal("2.50"), 50);
        targetProduct.setId(targetProductId);
        
        otherProduct = new Product("Snack Bar", ProductCategory.FOOD_BEVERAGE, new BigDecimal("1.75"), 30);
        otherProduct.setId(UUID.randomUUID());
        
        // Create cart calculation with test items (6 energy drinks, 2 snack bars)
        CartCalculation.LineItem targetItem = new CartCalculation.LineItem(
                targetProduct.getId(), 
                targetProduct.getName(), 
                6, 
                targetProduct.getPrice(),
                targetProduct
        );
        
        CartCalculation.LineItem otherItem = new CartCalculation.LineItem(
                otherProduct.getId(), 
                otherProduct.getName(), 
                2, 
                otherProduct.getPrice(),
                otherProduct
        );
        
        calculation = new CartCalculation(List.of(targetItem, otherItem));
    }
    
    @Test
    void testApplyValidBuy2Get1Free() {
        // Create Buy 2 Get 1 Free promotion
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // With 6 items: 6/2 = 3 sets, so 3 free items
        // Discount should be 3 * $2.50 = $7.50
        CartCalculation.LineItem targetItem = result.getItems().get(0);
        CartCalculation.LineItem otherItem = result.getItems().get(1);
        
        assertEquals(new BigDecimal("7.50"), targetItem.getDiscountApplied());
        assertEquals(new BigDecimal("7.50"), targetItem.getFinalLineTotal()); // $15.00 - $7.50
        assertEquals(new BigDecimal("0.00"), otherItem.getDiscountApplied());
        
        // Verify applied promotion was recorded
        assertEquals(1, result.getAppliedPromotions().size());
        CartCalculation.AppliedPromotion appliedPromotion = result.getAppliedPromotions().get(0);
        assertEquals("BUY_X_GET_Y", appliedPromotion.getType());
        assertEquals("Buy 2 Get 1 Free - Energy Drink", appliedPromotion.getDescription());
        assertEquals(new BigDecimal("7.50"), appliedPromotion.getDiscountAmount());
    }
    
    @Test
    void testApplyValidBuy3Get2Free() {
        // Create Buy 3 Get 2 Free promotion
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 3);
        parameters.put("getQuantity", 2);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // With 6 items: 6/3 = 2 sets, so 4 free items (2 sets * 2 free each)
        // Discount should be 4 * $2.50 = $10.00
        CartCalculation.LineItem targetItem = result.getItems().get(0);
        
        assertEquals(new BigDecimal("10.00"), targetItem.getDiscountApplied());
        assertEquals(new BigDecimal("5.00"), targetItem.getFinalLineTotal()); // $15.00 - $10.00
        
        // Verify applied promotion was recorded
        assertEquals(1, result.getAppliedPromotions().size());
        CartCalculation.AppliedPromotion appliedPromotion = result.getAppliedPromotions().get(0);
        assertEquals("Buy 3 Get 2 Free - Energy Drink", appliedPromotion.getDescription());
        assertEquals(new BigDecimal("10.00"), appliedPromotion.getDiscountAmount());
    }
    
    @Test
    void testApplyInsufficientQuantity() {
        // Create Buy 10 Get 1 Free promotion (need 10, but only have 6)
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 10);
        parameters.put("getQuantity", 1);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // No discount should be applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // No promotion should be recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyProductNotInCart() {
        // Create promotion for product not in cart
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", UUID.randomUUID().toString()); // Different product
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // No discount should be applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // No promotion should be recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyInvalidProductId() {
        // Create promotion with invalid UUID
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", "invalid-uuid");
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // No discount should be applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // No promotion should be recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyMissingParameters() {
        // Create promotion with missing parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 2);
        // Missing getQuantity
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(calculation, promotion);
        
        // No discount should be applied
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        
        // No promotion should be recorded
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyInvalidQuantities() {
        // Test zero buy quantity
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 0);
        parameters.put("getQuantity", 1);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        CartCalculation result = rule.apply(calculation, promotion);
        
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        assertEquals(0, result.getAppliedPromotions().size());
        
        // Test negative get quantity
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", -1);
        
        promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        result = rule.apply(calculation, promotion);
        
        for (CartCalculation.LineItem item : result.getItems()) {
            assertEquals(new BigDecimal("0.00"), item.getDiscountApplied());
        }
        assertEquals(0, result.getAppliedPromotions().size());
    }
    
    @Test
    void testApplyPartialSets() {
        // Create cart with 5 items and Buy 2 Get 1 Free
        CartCalculation.LineItem targetItem = new CartCalculation.LineItem(
                targetProduct.getId(), 
                targetProduct.getName(), 
                5, 
                targetProduct.getPrice(),
                targetProduct
        );
        
        CartCalculation partialCalculation = new CartCalculation(List.of(targetItem));
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);
        
        Promotion promotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        
        // Apply the rule
        CartCalculation result = rule.apply(partialCalculation, promotion);
        
        // With 5 items: 5/2 = 2 sets (integer division), so 2 free items
        // Discount should be 2 * $2.50 = $5.00
        CartCalculation.LineItem resultItem = result.getItems().get(0);
        
        assertEquals(new BigDecimal("5.00"), resultItem.getDiscountApplied());
        assertEquals(new BigDecimal("7.50"), resultItem.getFinalLineTotal()); // $12.50 - $5.00
    }
    
    @Test
    void testIsApplicable() {
        // Test valid promotion
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", targetProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);
        
        Promotion validPromotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 1);
        assertTrue(rule.isApplicable(validPromotion));
        
        // Test inactive promotion
        Promotion inactivePromotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, false, 1);
        assertFalse(rule.isApplicable(inactivePromotion));
        
        // Test wrong type
        Promotion wrongTypePromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        assertFalse(rule.isApplicable(wrongTypePromotion));
        
        // Test null promotion
        assertFalse(rule.isApplicable(null));
    }
    
    @Test
    void testGetPriority() {
        assertEquals(2, rule.getPriority());
    }
}