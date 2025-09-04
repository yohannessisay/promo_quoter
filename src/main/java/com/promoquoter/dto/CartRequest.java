package com.promoquoter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

/**
 * DTO for cart quote and confirm requests
 */
@Schema(description = "Request payload for cart operations (quote and confirm)")
public class CartRequest {
    
    @Schema(description = "List of items in the cart", required = true, example = "[{\"productId\":\"123e4567-e89b-12d3-a456-426614174000\",\"qty\":2}]")
    @NotNull(message = "Items list cannot be null")
    @NotEmpty(message = "Items list cannot be empty")
    @Valid
    private List<CartItem> items;
    
    @Schema(description = "Customer segment for targeted promotions", example = "REGULAR", allowableValues = {"REGULAR", "PREMIUM", "VIP"})
    private String customerSegment;
    
    public CartRequest() {}
    
    public CartRequest(List<CartItem> items) {
        this.items = items;
    }
    
    public CartRequest(List<CartItem> items, String customerSegment) {
        this.items = items;
        this.customerSegment = customerSegment;
    }
    
    // Getters and setters
    public List<CartItem> getItems() {
        return items;
    }
    
    public void setItems(List<CartItem> items) {
        this.items = items;
    }
    
    public String getCustomerSegment() {
        return customerSegment;
    }
    
    public void setCustomerSegment(String customerSegment) {
        this.customerSegment = customerSegment;
    }
    
    /**
     * Represents an item in the cart request
     */
    @Schema(description = "Individual item in the cart")
    public static class CartItem {
        
        @Schema(description = "Unique identifier of the product", required = true, example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull(message = "Product ID cannot be null")
        private UUID productId;
        
        @Schema(description = "Quantity of the product to add to cart", required = true, example = "2", minimum = "1")
        @NotNull(message = "Quantity cannot be null")
        @Positive(message = "Quantity must be positive")
        private Integer qty;
        
        public CartItem() {}
        
        public CartItem(UUID productId, Integer qty) {
            this.productId = productId;
            this.qty = qty;
        }
        
        // Getters and setters
        public UUID getProductId() {
            return productId;
        }
        
        public void setProductId(UUID productId) {
            this.productId = productId;
        }
        
        public Integer getQty() {
            return qty;
        }
        
        public void setQty(Integer qty) {
            this.qty = qty;
        }
    }
}