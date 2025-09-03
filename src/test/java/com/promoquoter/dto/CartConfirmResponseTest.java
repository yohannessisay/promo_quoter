package com.promoquoter.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CartConfirmResponseTest {
    
    @Test
    void testCartConfirmResponseCreation() {
        // Given
        UUID orderId = UUID.randomUUID();
        UUID productId1 = UUID.randomUUID();
        UUID productId2 = UUID.randomUUID();
        
        List<CartConfirmResponse.ReservedItem> reservedItems = List.of(
            new CartConfirmResponse.ReservedItem(productId1, 2),
            new CartConfirmResponse.ReservedItem(productId2, 1)
        );
        
        // When
        CartConfirmResponse response = new CartConfirmResponse(
            orderId,
            new BigDecimal("33.00"),
            reservedItems
        );
        
        // Then
        assertNotNull(response);
        assertEquals(orderId, response.getOrderId());
        assertEquals(new BigDecimal("33.00"), response.getFinalPrice());
        assertEquals(2, response.getReservedItems().size());
        
        CartConfirmResponse.ReservedItem firstItem = response.getReservedItems().get(0);
        assertEquals(productId1, firstItem.getProductId());
        assertEquals(2, firstItem.getReservedQuantity());
        
        CartConfirmResponse.ReservedItem secondItem = response.getReservedItems().get(1);
        assertEquals(productId2, secondItem.getProductId());
        assertEquals(1, secondItem.getReservedQuantity());
    }
    
    @Test
    void testReservedItemCreation() {
        // Given
        UUID productId = UUID.randomUUID();
        
        // When
        CartConfirmResponse.ReservedItem item = new CartConfirmResponse.ReservedItem(productId, 5);
        
        // Then
        assertEquals(productId, item.getProductId());
        assertEquals(5, item.getReservedQuantity());
    }
    
    @Test
    void testCartConfirmResponseSetters() {
        // Given
        CartConfirmResponse response = new CartConfirmResponse();
        UUID orderId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        
        List<CartConfirmResponse.ReservedItem> reservedItems = List.of(
            new CartConfirmResponse.ReservedItem(productId, 3)
        );
        
        // When
        response.setOrderId(orderId);
        response.setFinalPrice(new BigDecimal("25.50"));
        response.setReservedItems(reservedItems);
        
        // Then
        assertEquals(orderId, response.getOrderId());
        assertEquals(new BigDecimal("25.50"), response.getFinalPrice());
        assertEquals(1, response.getReservedItems().size());
        assertEquals(productId, response.getReservedItems().get(0).getProductId());
        assertEquals(3, response.getReservedItems().get(0).getReservedQuantity());
    }
    
    @Test
    void testReservedItemSetters() {
        // Given
        CartConfirmResponse.ReservedItem item = new CartConfirmResponse.ReservedItem();
        UUID productId = UUID.randomUUID();
        
        // When
        item.setProductId(productId);
        item.setReservedQuantity(7);
        
        // Then
        assertEquals(productId, item.getProductId());
        assertEquals(7, item.getReservedQuantity());
    }
    
    @Test
    void testEmptyReservedItems() {
        // Given
        UUID orderId = UUID.randomUUID();
        
        // When
        CartConfirmResponse response = new CartConfirmResponse(
            orderId,
            new BigDecimal("0.00"),
            List.of()
        );
        
        // Then
        assertEquals(orderId, response.getOrderId());
        assertEquals(new BigDecimal("0.00"), response.getFinalPrice());
        assertTrue(response.getReservedItems().isEmpty());
    }
}