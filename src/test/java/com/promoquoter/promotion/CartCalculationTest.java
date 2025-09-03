package com.promoquoter.promotion;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CartCalculationTest {
    
    private Product product1;
    private Product product2;
    private CartCalculation calculation;
    
    @BeforeEach
    void setUp() {
        product1 = new Product("Laptop", ProductCategory.ELECTRONICS, new BigDecimal("1000.00"), 10);
        product1.setId(UUID.randomUUID());
        
        product2 = new Product("Mouse", ProductCategory.ELECTRONICS, new BigDecimal("25.50"), 20);
        product2.setId(UUID.randomUUID());
        
        CartCalculation.LineItem item1 = new CartCalculation.LineItem(
                product1.getId(), product1.getName(), 2, product1.getPrice(), product1);
        CartCalculation.LineItem item2 = new CartCalculation.LineItem(
                product2.getId(), product2.getName(), 3, product2.getPrice(), product2);
        
        calculation = new CartCalculation(List.of(item1, item2));
    }
    
    @Test
    void testGetSubtotal() {
        // Subtotal should be (2 * $1000.00) + (3 * $25.50) = $2076.50
        assertEquals(new BigDecimal("2076.50"), calculation.getSubtotal());
    }
    
    @Test
    void testGetTotalDiscountInitially() {
        // Initially no discounts applied
        assertEquals(BigDecimal.ZERO.setScale(2), calculation.getTotalDiscount());
    }
    
    @Test
    void testGetFinalTotalInitially() {
        // Initially final total equals subtotal
        assertEquals(new BigDecimal("2076.50"), calculation.getFinalTotal());
    }
    
    @Test
    void testGetTotalDiscountAfterApplying() {
        // Apply discounts to items
        calculation.getItems().get(0).applyDiscount(new BigDecimal("100.00"));
        calculation.getItems().get(1).applyDiscount(new BigDecimal("5.50"));
        
        assertEquals(new BigDecimal("105.50"), calculation.getTotalDiscount());
    }
    
    @Test
    void testGetFinalTotalAfterDiscount() {
        // Apply discounts to items
        calculation.getItems().get(0).applyDiscount(new BigDecimal("100.00"));
        calculation.getItems().get(1).applyDiscount(new BigDecimal("5.50"));
        
        // Final total should be $2076.50 - $105.50 = $1971.00
        assertEquals(new BigDecimal("1971.00"), calculation.getFinalTotal());
    }
    
    @Test
    void testAddAppliedPromotion() {
        CartCalculation.AppliedPromotion promotion = new CartCalculation.AppliedPromotion(
                "TEST_PROMOTION", "Test Description", new BigDecimal("50.00"));
        
        calculation.addAppliedPromotion(promotion);
        
        assertEquals(1, calculation.getAppliedPromotions().size());
        assertEquals("TEST_PROMOTION", calculation.getAppliedPromotions().get(0).getType());
    }
    
    @Test
    void testLineItemConstructor() {
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product1.getId(), product1.getName(), 3, product1.getPrice(), product1);
        
        assertEquals(product1.getId(), item.getProductId());
        assertEquals(product1.getName(), item.getProductName());
        assertEquals(3, item.getQuantity());
        assertEquals(product1.getPrice(), item.getUnitPrice());
        assertEquals(new BigDecimal("3000.00"), item.getLineTotal());
        assertEquals(BigDecimal.ZERO, item.getDiscountApplied());
        assertEquals(product1, item.getProduct());
    }
    
    @Test
    void testLineItemApplyDiscount() {
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product1.getId(), product1.getName(), 2, product1.getPrice(), product1);
        
        item.applyDiscount(new BigDecimal("150.00"));
        item.applyDiscount(new BigDecimal("50.00"));
        
        assertEquals(new BigDecimal("200.00"), item.getDiscountApplied());
        assertEquals(new BigDecimal("1800.00"), item.getFinalLineTotal());
    }
    
    @Test
    void testLineItemGetFinalLineTotalNeverNegative() {
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product2.getId(), product2.getName(), 1, product2.getPrice(), product2);
        
        // Apply discount larger than line total
        item.applyDiscount(new BigDecimal("100.00"));
        
        // Final total should be 0, not negative
        assertEquals(BigDecimal.ZERO.setScale(2), item.getFinalLineTotal());
    }
    
    @Test
    void testLineItemQuantityUpdate() {
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product1.getId(), product1.getName(), 2, product1.getPrice(), product1);
        
        assertEquals(new BigDecimal("2000.00"), item.getLineTotal());
        
        item.setQuantity(5);
        assertEquals(new BigDecimal("5000.00"), item.getLineTotal());
    }
    
    @Test
    void testLineItemUnitPriceUpdate() {
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product1.getId(), product1.getName(), 2, product1.getPrice(), product1);
        
        assertEquals(new BigDecimal("2000.00"), item.getLineTotal());
        
        item.setUnitPrice(new BigDecimal("1200.00"));
        assertEquals(new BigDecimal("2400.00"), item.getLineTotal());
    }
    
    @Test
    void testAppliedPromotionConstructor() {
        CartCalculation.AppliedPromotion promotion = new CartCalculation.AppliedPromotion(
                "PERCENT_OFF_CATEGORY", "10% off Electronics", new BigDecimal("123.456"));
        
        assertEquals("PERCENT_OFF_CATEGORY", promotion.getType());
        assertEquals("10% off Electronics", promotion.getDescription());
        assertEquals(new BigDecimal("123.46"), promotion.getDiscountAmount()); // Should be rounded to 2 decimal places
    }
    
    @Test
    void testRoundingBehavior() {
        // Test HALF_UP rounding in various scenarios
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product1.getId(), product1.getName(), 3, new BigDecimal("33.333"), product1);
        
        // 3 * 33.333 = 99.999, should round to 100.00
        assertEquals(new BigDecimal("99.999").setScale(2, java.math.RoundingMode.HALF_UP), item.getLineTotal());
        
        // Apply discount with rounding
        item.applyDiscount(new BigDecimal("12.345"));
        assertEquals(new BigDecimal("12.35"), item.getDiscountApplied());
    }
}