package com.promoquoter.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTO for cart quote responses
 */
public class CartResponse {
    
    private List<CartLineItem> items;
    private BigDecimal subtotal;
    private BigDecimal totalDiscount;
    private BigDecimal finalTotal;
    private List<AppliedPromotionDto> appliedPromotions;
    
    public CartResponse() {}
    
    public CartResponse(List<CartLineItem> items, BigDecimal subtotal, 
                       BigDecimal totalDiscount, BigDecimal finalTotal,
                       List<AppliedPromotionDto> appliedPromotions) {
        this.items = items;
        this.subtotal = subtotal;
        this.totalDiscount = totalDiscount;
        this.finalTotal = finalTotal;
        this.appliedPromotions = appliedPromotions;
    }
    
    // Getters and setters
    public List<CartLineItem> getItems() {
        return items;
    }
    
    public void setItems(List<CartLineItem> items) {
        this.items = items;
    }
    
    public BigDecimal getSubtotal() {
        return subtotal;
    }
    
    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }
    
    public BigDecimal getTotalDiscount() {
        return totalDiscount;
    }
    
    public void setTotalDiscount(BigDecimal totalDiscount) {
        this.totalDiscount = totalDiscount;
    }
    
    public BigDecimal getFinalTotal() {
        return finalTotal;
    }
    
    public void setFinalTotal(BigDecimal finalTotal) {
        this.finalTotal = finalTotal;
    }
    
    public List<AppliedPromotionDto> getAppliedPromotions() {
        return appliedPromotions;
    }
    
    public void setAppliedPromotions(List<AppliedPromotionDto> appliedPromotions) {
        this.appliedPromotions = appliedPromotions;
    }
    
    /**
     * Represents a line item in the cart response
     */
    public static class CartLineItem {
        private UUID productId;
        private String productName;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
        private BigDecimal discountApplied;
        private BigDecimal finalLineTotal;
        
        public CartLineItem() {}
        
        public CartLineItem(UUID productId, String productName, Integer quantity,
                           BigDecimal unitPrice, BigDecimal lineTotal,
                           BigDecimal discountApplied, BigDecimal finalLineTotal) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.lineTotal = lineTotal;
            this.discountApplied = discountApplied;
            this.finalLineTotal = finalLineTotal;
        }
        
        // Getters and setters
        public UUID getProductId() {
            return productId;
        }
        
        public void setProductId(UUID productId) {
            this.productId = productId;
        }
        
        public String getProductName() {
            return productName;
        }
        
        public void setProductName(String productName) {
            this.productName = productName;
        }
        
        public Integer getQuantity() {
            return quantity;
        }
        
        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
        
        public BigDecimal getUnitPrice() {
            return unitPrice;
        }
        
        public void setUnitPrice(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
        }
        
        public BigDecimal getLineTotal() {
            return lineTotal;
        }
        
        public void setLineTotal(BigDecimal lineTotal) {
            this.lineTotal = lineTotal;
        }
        
        public BigDecimal getDiscountApplied() {
            return discountApplied;
        }
        
        public void setDiscountApplied(BigDecimal discountApplied) {
            this.discountApplied = discountApplied;
        }
        
        public BigDecimal getFinalLineTotal() {
            return finalLineTotal;
        }
        
        public void setFinalLineTotal(BigDecimal finalLineTotal) {
            this.finalLineTotal = finalLineTotal;
        }
    }
    
    /**
     * Represents an applied promotion in the response
     */
    public static class AppliedPromotionDto {
        private String type;
        private String description;
        private BigDecimal discountAmount;
        
        public AppliedPromotionDto() {}
        
        public AppliedPromotionDto(String type, String description, BigDecimal discountAmount) {
            this.type = type;
            this.description = description;
            this.discountAmount = discountAmount;
        }
        
        // Getters and setters
        public String getType() {
            return type;
        }
        
        public void setType(String type) {
            this.type = type;
        }
        
        public String getDescription() {
            return description;
        }
        
        public void setDescription(String description) {
            this.description = description;
        }
        
        public BigDecimal getDiscountAmount() {
            return discountAmount;
        }
        
        public void setDiscountAmount(BigDecimal discountAmount) {
            this.discountAmount = discountAmount;
        }
    }
}