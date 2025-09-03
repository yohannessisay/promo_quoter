package com.promoquoter.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StockReservationExceptionTest {

    @Test
    void constructor_WithMessage_SetsMessage() {
        // Given
        String message = "Stock reservation failed due to concurrent modification";

        // When
        StockReservationException exception = new StockReservationException(message);

        // Then
        assertEquals(message, exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    void constructor_WithMessageAndCause_SetsBoth() {
        // Given
        String message = "Stock reservation failed";
        Throwable cause = new RuntimeException("Optimistic locking failure");

        // When
        StockReservationException exception = new StockReservationException(message, cause);

        // Then
        assertEquals(message, exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
}