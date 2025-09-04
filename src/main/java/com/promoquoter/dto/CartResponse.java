package com.promoquoter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTO for cart quote responses
 */
@Schema(description = "Response containing cart pricing details with applied promotions")
public class CartResponse {
    
    @Schema(description = "Itemized breakdown of cart items with pricing details")
    private List<CartLineItem> items;
    
    @Schema(description = "Subtotal before any discounts", example = "1999.98")
    private BigDecimal subtotal;
    
    @Schema(description = "Total discount amount applied", example = "199.99")
    private BigDecimal totalDiscount;
    
    @Schema(description = "Final total after all discounts", example = "1799.99")
    private BigDecimal finalTotal;
    
    @Schema(description = "List of promotions applied to this cart")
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
    @Schema(description = "Individual line item in the cart with pricing breakdown")
    public static class CartLineItem {
        @Schema(description = "Product identifier", example = "123e4567-e89b-12d3-a456-426614174000")
        private UUID productId;
        
        @Schema(description = "Product name", example = "Gaming Laptop")
        private String productName;
        
        @Schema(description = "Quantity ordered", example = "2")
        private Integer quantity;
        
        @Schema(description = "Unit price of the product", example = "999.99")
        private BigDecimal unitPrice;
        
        @Schema(description = "Line total before discounts", example = "1999.98")
        private BigDecimal lineTotal;
        
        @Schema(description = "Discount applied to this line", example = "199.99")
        private BigDecimal discountApplied;
        
        @Schema(description = "Final line total after discounts", example = "1799.99")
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
    @Schema(description = "Details of a promotion applied to the cart")
    public static class AppliedPromotionDto {
        @Schema(description = "Type of promotion", example = "PERCENT_OFF_CATEGORY")
        private String type;
        
        @Schema(description = "Human-readable description of the promotion", example = "10% off Electronics")
        private String description;
        
        @Schema(description = "Discount amount applied by this promotion", example = "199.99")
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