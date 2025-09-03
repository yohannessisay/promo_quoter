package com.promoquoter.exception;

/**
 * Exception thrown when stock reservation fails due to concurrency issues.
 */
public class StockReservationException extends RuntimeException {

    public StockReservationException(String message) {
        super(message);
    }

    public StockReservationException(String message, Throwable cause) {
        super(message, cause);
    }
}