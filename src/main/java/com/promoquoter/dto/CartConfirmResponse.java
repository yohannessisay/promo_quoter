package com.promoquoter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class CartConfirmResponse {
    
    @NotNull
    private UUID orderId;
    
    @NotNull
    @Positive
    private BigDecimal finalPrice;
    
    @Valid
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
    
    public static class ReservedItem {
        @NotNull
        private UUID productId;
        
        @NotNull
        @Positive
        private Integer reservedQuantity;
        
        public ReservedItem() {}
        
        public ReservedItem(UUID productId, Integer reservedQuantity) {
            this.productId = productId;
            this.reservedQuantity = reservedQuantity;
        }
        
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