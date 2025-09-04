package com.promoquoter.promotion;

import com.promoquoter.entity.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Internal model for cart price calculations during promotion processing.
 * Tracks line items, discounts, and applied promotions.
 */
public class CartCalculation {
    
    private List<LineItem> items;
    private List<AppliedPromotion> appliedPromotions;
    
    public CartCalculation() {
        this.items = new ArrayList<>();
        this.appliedPromotions = new ArrayList<>();
    }
    
    public CartCalculation(List<LineItem> items) {
        this.items = new ArrayList<>(items);
        this.appliedPromotions = new ArrayList<>();
    }
    
    /**
     * Get the subtotal before any discounts
     */
    public BigDecimal getSubtotal() {
        return items.stream()
                .map(LineItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Get the total discount amount applied
     */
    public BigDecimal getTotalDiscount() {
        return items.stream()
                .map(LineItem::getDiscountApplied)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Get the final total after all discounts
     */
    public BigDecimal getFinalTotal() {
        BigDecimal total = items.stream()
                .map(LineItem::getFinalLineTotal)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        return total.setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Add a promotion as applied to this calculation
     */
    public void addAppliedPromotion(AppliedPromotion promotion) {
        this.appliedPromotions.add(promotion);
    }
    
    // Getters and setters
    public List<LineItem> getItems() {
        return items;
    }
    
    public void setItems(List<LineItem> items) {
        this.items = items;
    }
    
    public List<AppliedPromotion> getAppliedPromotions() {
        return appliedPromotions;
    }
    
    public void setAppliedPromotions(List<AppliedPromotion> appliedPromotions) {
        this.appliedPromotions = appliedPromotions;
    }
    
    /**
     * Represents a line item in the cart calculation
     */
    public static class LineItem {
        private UUID productId;
        private String productName;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
        private BigDecimal discountApplied = new BigDecimal("0.00");
        private Product product; // Reference to full product for rule processing
        
        public LineItem(UUID productId, String productName, int quantity, BigDecimal unitPrice, Product product) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
            this.product = product;
        }
        
        /**
         * Apply a discount to this line item
         */
        public void applyDiscount(BigDecimal discount) {
            this.discountApplied = this.discountApplied.add(discount).setScale(2, RoundingMode.HALF_UP);
        }
        
        /**
         * Get the final line total after discounts (ensuring it doesn't go negative)
         */
        public BigDecimal getFinalLineTotal() {
            BigDecimal finalTotal = lineTotal.subtract(discountApplied);
            BigDecimal result = finalTotal.max(new BigDecimal("0.00"));
            return result.setScale(2, RoundingMode.HALF_UP);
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
        
        public int getQuantity() {
            return quantity;
        }
        
        public void setQuantity(int quantity) {
            this.quantity = quantity;
            this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
        }
        
        public BigDecimal getUnitPrice() {
            return unitPrice;
        }
        
        public void setUnitPrice(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
            this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
        }
        
        public BigDecimal getLineTotal() {
            return lineTotal;
        }
        
        public BigDecimal getDiscountApplied() {
            return discountApplied;
        }
        
        public void setDiscountApplied(BigDecimal discountApplied) {
            this.discountApplied = discountApplied;
        }
        
        public Product getProduct() {
            return product;
        }
        
        public void setProduct(Product product) {
            this.product = product;
        }
    }
    
    /**
     * Represents a promotion that has been applied to the cart
     */
    public static class AppliedPromotion {
        private String type;
        private String description;
        private BigDecimal discountAmount;
        
        public AppliedPromotion(String type, String description, BigDecimal discountAmount) {
            this.type = type;
            this.description = description;
            this.discountAmount = discountAmount.setScale(2, RoundingMode.HALF_UP);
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