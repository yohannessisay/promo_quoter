package com.promoquoter.exception;

import java.util.UUID;

/**
 * Exception thrown when there is insufficient stock to fulfill a request.
 */
public class InsufficientStockException extends RuntimeException {

    private final UUID productId;
    private final int requestedQuantity;
    private final int availableStock;

    public InsufficientStockException(UUID productId, int requestedQuantity, int availableStock) {
        super(String.format("Insufficient stock for product %s. Requested: %d, Available: %d", 
              productId, requestedQuantity, availableStock));
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
        this.availableStock = availableStock;
    }

    public UUID getProductId() {
        return productId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }

    public int getAvailableStock() {
        return availableStock;
    }
}