package com.promoquoter.exception;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InsufficientStockExceptionTest {

    @Test
    void constructor_SetsAllFields() {
        // Given
        UUID productId = UUID.randomUUID();
        int requestedQuantity = 50;
        int availableStock = 30;

        // When
        InsufficientStockException exception = new InsufficientStockException(productId, requestedQuantity, availableStock);

        // Then
        assertEquals(productId, exception.getProductId());
        assertEquals(requestedQuantity, exception.getRequestedQuantity());
        assertEquals(availableStock, exception.getAvailableStock());
        
        String expectedMessage = String.format("Insufficient stock for product %s. Requested: %d, Available: %d", 
                                             productId, requestedQuantity, availableStock);
        assertEquals(expectedMessage, exception.getMessage());
    }

    @Test
    void getMessage_ContainsAllRelevantInformation() {
        // Given
        UUID productId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        int requestedQuantity = 100;
        int availableStock = 25;

        // When
        InsufficientStockException exception = new InsufficientStockException(productId, requestedQuantity, availableStock);

        // Then
        String message = exception.getMessage();
        assertTrue(message.contains(productId.toString()));
        assertTrue(message.contains("100"));
        assertTrue(message.contains("25"));
        assertTrue(message.contains("Insufficient stock"));
    }
}