package com.promoquoter.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTO for cart confirm responses
 */
public class CartConfirmResponse {
    
    private UUID orderId;
    private BigDecimal finalPrice;
    private List<ReservedItem> reservedItems;
    
    public CartConfirmResponse() {}
    
    public CartConfirmResponse(UUID orderId, BigDecimal finalPrice, List<ReservedItem> reservedItems) {
        this.orderId = orderId;
        this.finalPrice = finalPrice;
        this.reservedItems = reservedItems;
    }
    
    // Getters and setters
    public UUID getOrderId() {
        return orderId;
    }
    
    public void setOrderId(UUID orderId) {
        this.orderId = orderId;
    }
    
    public BigDecimal getFinalPrice() {
        return finalPrice;
    }
    
    public void setFinalPrice(BigDecimal finalPrice) {
        this.finalPrice = finalPrice;
    }
    
    public List<ReservedItem> getReservedItems() {
        return reservedItems;
    }
    
    public void setReservedItems(List<ReservedItem> reservedItems) {
        this.reservedItems = reservedItems;
    }
    
    /**
     * Represents a reserved item in the confirm response
     */
    public static class ReservedItem {
        private UUID productId;
        private Integer reservedQuantity;
        
        public ReservedItem() {}
        
        public ReservedItem(UUID productId, Integer reservedQuantity) {
            this.productId = productId;
            this.reservedQuantity = reservedQuantity;
        }
        
        // Getters and setters
        public UUID getProductId() {
            return productId;
        }
        
        public void setProductId(UUID productId) {
            this.productId = productId;
        }
        
        public Integer getReservedQuantity() {
            return reservedQuantity;
        }
        
        public void setReservedQuantity(Integer reservedQuantity) {
            this.reservedQuantity = reservedQuantity;
        }
    }
}