package com.promoquoter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

/**
 * DTO for cart quote and confirm requests
 */
public class CartRequest {
    
    @NotNull(message = "Items list cannot be null")
    @NotEmpty(message = "Items list cannot be empty")
    @Valid
    private List<CartItem> items;
    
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
    public static class CartItem {
        
        @NotNull(message = "Product ID cannot be null")
        private UUID productId;
        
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