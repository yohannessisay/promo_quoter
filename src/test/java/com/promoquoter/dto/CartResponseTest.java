package com.promoquoter.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CartResponseTest {
    
    @Test
    void testCartResponseCreation() {
        // Given
        UUID productId1 = UUID.randomUUID();
        UUID productId2 = UUID.randomUUID();
        
        List<CartResponse.CartLineItem> items = List.of(
            new CartResponse.CartLineItem(
                productId1, "Product 1", 2, 
                new BigDecimal("10.00"), new BigDecimal("20.00"),
                new BigDecimal("2.00"), new BigDecimal("18.00")
            ),
            new CartResponse.CartLineItem(
                productId2, "Product 2", 1,
                new BigDecimal("15.00"), new BigDecimal("15.00"),
                new BigDecimal("0.00"), new BigDecimal("15.00")
            )
        );
        
        List<CartResponse.AppliedPromotionDto> promotions = List.of(
            new CartResponse.AppliedPromotionDto("PERCENT_OFF_CATEGORY", "10% off Electronics", new BigDecimal("2.00"))
        );
        
        // When
        CartResponse response = new CartResponse(
            items,
            new BigDecimal("35.00"),
            new BigDecimal("2.00"),
            new BigDecimal("33.00"),
            promotions
        );
        
        // Then
        assertNotNull(response);
        assertEquals(2, response.getItems().size());
        assertEquals(new BigDecimal("35.00"), response.getSubtotal());
        assertEquals(new BigDecimal("2.00"), response.getTotalDiscount());
        assertEquals(new BigDecimal("33.00"), response.getFinalTotal());
        assertEquals(1, response.getAppliedPromotions().size());
    }
    
    @Test
    void testCartLineItemCreation() {
        // Given
        UUID productId = UUID.randomUUID();
        
        // When
        CartResponse.CartLineItem item = new CartResponse.CartLineItem(
            productId, "Test Product", 3,
            new BigDecimal("12.50"), new BigDecimal("37.50"),
            new BigDecimal("3.75"), new BigDecimal("33.75")
        );
        
        // Then
        assertEquals(productId, item.getProductId());
        assertEquals("Test Product", item.getProductName());
        assertEquals(3, item.getQuantity());
        assertEquals(new BigDecimal("12.50"), item.getUnitPrice());
        assertEquals(new BigDecimal("37.50"), item.getLineTotal());
        assertEquals(new BigDecimal("3.75"), item.getDiscountApplied());
        assertEquals(new BigDecimal("33.75"), item.getFinalLineTotal());
    }
    
    @Test
    void testAppliedPromotionDtoCreation() {
        // When
        CartResponse.AppliedPromotionDto promotion = new CartResponse.AppliedPromotionDto(
            "BUY_X_GET_Y", "Buy 2 Get 1 Free", new BigDecimal("10.00")
        );
        
        // Then
        assertEquals("BUY_X_GET_Y", promotion.getType());
        assertEquals("Buy 2 Get 1 Free", promotion.getDescription());
        assertEquals(new BigDecimal("10.00"), promotion.getDiscountAmount());
    }
    
    @Test
    void testCartResponseSetters() {
        // Given
        CartResponse response = new CartResponse();
        UUID productId = UUID.randomUUID();
        
        List<CartResponse.CartLineItem> items = List.of(
            new CartResponse.CartLineItem(
                productId, "Product", 1,
                new BigDecimal("5.00"), new BigDecimal("5.00"),
                new BigDecimal("0.50"), new BigDecimal("4.50")
            )
        );
        
        List<CartResponse.AppliedPromotionDto> promotions = List.of(
            new CartResponse.AppliedPromotionDto("TEST", "Test Promotion", new BigDecimal("0.50"))
        );
        
        // When
        response.setItems(items);
        response.setSubtotal(new BigDecimal("5.00"));
        response.setTotalDiscount(new BigDecimal("0.50"));
        response.setFinalTotal(new BigDecimal("4.50"));
        response.setAppliedPromotions(promotions);
        
        // Then
        assertEquals(1, response.getItems().size());
        assertEquals(new BigDecimal("5.00"), response.getSubtotal());
        assertEquals(new BigDecimal("0.50"), response.getTotalDiscount());
        assertEquals(new BigDecimal("4.50"), response.getFinalTotal());
        assertEquals(1, response.getAppliedPromotions().size());
    }
    
    @Test
    void testCartLineItemSetters() {
        // Given
        CartResponse.CartLineItem item = new CartResponse.CartLineItem();
        UUID productId = UUID.randomUUID();
        
        // When
        item.setProductId(productId);
        item.setProductName("Updated Product");
        item.setQuantity(5);
        item.setUnitPrice(new BigDecimal("8.00"));
        item.setLineTotal(new BigDecimal("40.00"));
        item.setDiscountApplied(new BigDecimal("4.00"));
        item.setFinalLineTotal(new BigDecimal("36.00"));
        
        // Then
        assertEquals(productId, item.getProductId());
        assertEquals("Updated Product", item.getProductName());
        assertEquals(5, item.getQuantity());
        assertEquals(new BigDecimal("8.00"), item.getUnitPrice());
        assertEquals(new BigDecimal("40.00"), item.getLineTotal());
        assertEquals(new BigDecimal("4.00"), item.getDiscountApplied());
        assertEquals(new BigDecimal("36.00"), item.getFinalLineTotal());
    }
}