package com.promoquoter.exception;

/**
 * Exception thrown when an idempotency key is reused with different request data.
 */
public class IdempotencyKeyConflictException extends RuntimeException {
    
    private final String idempotencyKey;
    
    public IdempotencyKeyConflictException(String idempotencyKey) {
        super("Request data differs from original request with same idempotency key");
        this.idempotencyKey = idempotencyKey;
    }
    
    public IdempotencyKeyConflictException(String idempotencyKey, String message) {
        super(message);
        this.idempotencyKey = idempotencyKey;
    }
    
    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}