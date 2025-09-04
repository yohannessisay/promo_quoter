package com.promoquoter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Response for confirmed cart with order details and reserved inventory")
public class CartConfirmResponse {
    
    @Schema(description = "Unique order identifier generated for this confirmed cart", example = "ORD-123e4567-e89b-12d3-a456-426614174000")
    @NotNull
    private UUID orderId;
    
    @Schema(description = "Final price after all promotions and discounts", example = "1799.99")
    @NotNull
    @Positive
    private BigDecimal finalPrice;
    
    @Schema(description = "List of items with reserved inventory")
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
    
    @Schema(description = "Item with reserved inventory")
    public static class ReservedItem {
        @Schema(description = "Product identifier", example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull
        private UUID productId;
        
        @Schema(description = "Quantity reserved from inventory", example = "2")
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