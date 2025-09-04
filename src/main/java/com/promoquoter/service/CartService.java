package com.promoquoter.service;

import com.promoquoter.dto.CartConfirmResponse;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.entity.IdempotencyKey;
import com.promoquoter.entity.Order;
import com.promoquoter.entity.OrderItem;
import com.promoquoter.entity.Product;
import com.promoquoter.exception.InsufficientStockException;
import com.promoquoter.exception.ProductNotFoundException;
import com.promoquoter.promotion.CartCalculation;
import com.promoquoter.repository.IdempotencyKeyRepository;
import com.promoquoter.repository.OrderRepository;
import com.promoquoter.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Service for handling cart operations including quote calculations.
 * Integrates with ProductService for product validation and PromotionEngine for discount application.
 */
@Service
@Transactional(readOnly = true)
public class CartService {

    private final ProductRepository productRepository;
    private final PromotionEngine promotionEngine;
    private final InventoryService inventoryService;
    private final OrderRepository orderRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    public CartService(ProductRepository productRepository, 
                      PromotionEngine promotionEngine,
                      InventoryService inventoryService,
                      OrderRepository orderRepository,
                      IdempotencyKeyRepository idempotencyKeyRepository) {
        this.productRepository = productRepository;
        this.promotionEngine = promotionEngine;
        this.inventoryService = inventoryService;
        this.orderRepository = orderRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
    }

    /**
     * Calculate a quote for the given cart request.
     * Validates products, calculates pricing, applies promotions, and builds response.
     * 
     * @param cartRequest The cart request containing items to quote
     * @return CartResponse with itemized pricing and applied promotions
     * @throws ProductNotFoundException if any product in the cart is not found
     * @throws IllegalArgumentException if cart request is invalid
     */
    public CartResponse calculateQuote(CartRequest cartRequest) {
        if (cartRequest == null) {
            throw new IllegalArgumentException("Cart request cannot be null");
        }
        
        if (cartRequest.getItems() == null || cartRequest.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cart items cannot be null or empty");
        }

        // Build initial cart calculation from request
        CartCalculation calculation = buildCartCalculation(cartRequest);
        
        // Apply promotions through the promotion engine
        CartCalculation finalCalculation = promotionEngine.applyPromotions(calculation);
        
        // Build and return the response
        return buildCartResponse(finalCalculation);
    }

    /**
     * Build the initial cart calculation from the request.
     * Validates products exist and creates line items with pricing.
     */
    private CartCalculation buildCartCalculation(CartRequest cartRequest) {
        List<CartCalculation.LineItem> lineItems = new ArrayList<>();
        
        for (CartRequest.CartItem requestItem : cartRequest.getItems()) {
            // Validate and get product
            Product product = validateAndGetProduct(requestItem.getProductId());
            
            // Create line item
            CartCalculation.LineItem lineItem = new CartCalculation.LineItem(
                product.getId(),
                product.getName(),
                requestItem.getQty(),
                product.getPrice(),
                product
            );
            
            lineItems.add(lineItem);
        }
        
        return new CartCalculation(lineItems);
    }

    /**
     * Validate that a product exists and return it.
     */
    private Product validateAndGetProduct(UUID productId) {
        return productRepository.findById(productId)
            .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    /**
     * Build the cart response from the final calculation.
     */
    private CartResponse buildCartResponse(CartCalculation calculation) {
        // Convert line items
        List<CartResponse.CartLineItem> responseItems = new ArrayList<>();
        for (CartCalculation.LineItem item : calculation.getItems()) {
            CartResponse.CartLineItem responseItem = new CartResponse.CartLineItem(
                item.getProductId(),
                item.getProductName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal(),
                item.getDiscountApplied(),
                item.getFinalLineTotal()
            );
            responseItems.add(responseItem);
        }
        
        // Convert applied promotions
        List<CartResponse.AppliedPromotionDto> appliedPromotions = new ArrayList<>();
        for (CartCalculation.AppliedPromotion promotion : calculation.getAppliedPromotions()) {
            CartResponse.AppliedPromotionDto promotionDto = new CartResponse.AppliedPromotionDto(
                promotion.getType(),
                promotion.getDescription(),
                promotion.getDiscountAmount()
            );
            appliedPromotions.add(promotionDto);
        }
        
        return new CartResponse(
            responseItems,
            calculation.getSubtotal(),
            calculation.getTotalDiscount(),
            calculation.getFinalTotal(),
            appliedPromotions
        );
    }

    /**
     * Confirm a cart purchase by reserving inventory and creating an order.
     * Handles idempotency to prevent duplicate orders and ensures atomic stock reservation.
     * 
     * @param cartRequest The cart request containing items to confirm
     * @param idempotencyKey Optional idempotency key to prevent duplicate processing
     * @return CartConfirmResponse with order ID, final price, and reserved items
     * @throws ProductNotFoundException if any product in the cart is not found
     * @throws InsufficientStockException if any product has insufficient stock
     * @throws IllegalArgumentException if cart request is invalid or idempotency key conflicts
     */
    @Transactional
    public CartConfirmResponse confirmCart(CartRequest cartRequest, String idempotencyKey) {
        if (cartRequest == null) {
            throw new IllegalArgumentException("Cart request cannot be null");
        }
        
        if (cartRequest.getItems() == null || cartRequest.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cart items cannot be null or empty");
        }

        // Check for existing idempotency key if provided
        if (idempotencyKey != null && !idempotencyKey.trim().isEmpty()) {
            Optional<IdempotencyKey> existingKey = idempotencyKeyRepository
                .findValidByKeyValue(idempotencyKey.trim(), LocalDateTime.now());
            
            if (existingKey.isPresent()) {
                // For now, we'll assume different data if the key exists
                // In a real implementation, we'd compare request hashes
                UUID existingOrderId = existingKey.get().getOrderId();
                Order existingOrder = orderRepository.findById(existingOrderId)
                    .orElseThrow(() -> new IllegalStateException("Order not found for idempotency key"));
                
                // Check if the request data matches (simplified check)
                if (!requestMatchesOrder(cartRequest, existingOrder)) {
                    throw new com.promoquoter.exception.IdempotencyKeyConflictException(idempotencyKey.trim());
                }
                
                return buildConfirmResponseFromOrder(existingOrder);
            }
        }

        // Calculate final pricing with promotions
        CartCalculation calculation = buildCartCalculation(cartRequest);
        CartCalculation finalCalculation = promotionEngine.applyPromotions(calculation);

        // Prepare stock reservation map
        Map<UUID, Integer> stockReservations = new HashMap<>();
        for (CartCalculation.LineItem item : finalCalculation.getItems()) {
            stockReservations.put(item.getProductId(), item.getQuantity());
        }

        // Reserve stock atomically (will throw exceptions if insufficient stock)
        inventoryService.reserveStock(stockReservations);

        try {
            // Create order and order items
            Order order = createOrder(finalCalculation);
            Order savedOrder = orderRepository.save(order);

            // Store idempotency key if provided
            if (idempotencyKey != null && !idempotencyKey.trim().isEmpty()) {
                IdempotencyKey keyEntity = new IdempotencyKey(idempotencyKey.trim(), savedOrder.getId());
                idempotencyKeyRepository.save(keyEntity);
            }

            // Build response
            return buildConfirmResponse(savedOrder, stockReservations);

        } catch (Exception e) {
            // If order creation fails, release the reserved stock
            inventoryService.releaseStock(stockReservations);
            throw e;
        }
    }

    /**
     * Create an Order entity from the final cart calculation.
     */
    private Order createOrder(CartCalculation calculation) {
        List<OrderItem> orderItems = new ArrayList<>();
        
        for (CartCalculation.LineItem item : calculation.getItems()) {
            OrderItem orderItem = new OrderItem(
                item.getProductId(),
                item.getProductName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getFinalLineTotal()
            );
            orderItems.add(orderItem);
        }
        
        return new Order(calculation.getFinalTotal(), orderItems);
    }

    /**
     * Build CartConfirmResponse from a saved order and stock reservations.
     */
    private CartConfirmResponse buildConfirmResponse(Order order, Map<UUID, Integer> stockReservations) {
        List<CartConfirmResponse.ReservedItem> reservedItems = new ArrayList<>();
        
        for (Map.Entry<UUID, Integer> entry : stockReservations.entrySet()) {
            CartConfirmResponse.ReservedItem reservedItem = new CartConfirmResponse.ReservedItem(
                entry.getKey(),
                entry.getValue()
            );
            reservedItems.add(reservedItem);
        }
        
        return new CartConfirmResponse(order.getId(), order.getTotalPrice(), reservedItems);
    }

    /**
     * Build CartConfirmResponse from an existing order (for idempotency).
     */
    private CartConfirmResponse buildConfirmResponseFromOrder(Order order) {
        List<CartConfirmResponse.ReservedItem> reservedItems = new ArrayList<>();
        
        for (OrderItem item : order.getItems()) {
            CartConfirmResponse.ReservedItem reservedItem = new CartConfirmResponse.ReservedItem(
                item.getProductId(),
                item.getQuantity()
            );
            reservedItems.add(reservedItem);
        }
        
        return new CartConfirmResponse(order.getId(), order.getTotalPrice(), reservedItems);
    }

    /**
     * Check if the cart request matches the existing order (simplified implementation).
     */
    private boolean requestMatchesOrder(CartRequest cartRequest, Order existingOrder) {
        // Simple check: compare number of items and their product IDs and quantities
        if (cartRequest.getItems().size() != existingOrder.getItems().size()) {
            return false;
        }
        
        // Create maps for comparison
        Map<UUID, Integer> requestItems = new HashMap<>();
        for (CartRequest.CartItem item : cartRequest.getItems()) {
            requestItems.put(item.getProductId(), item.getQty());
        }
        
        Map<UUID, Integer> orderItems = new HashMap<>();
        for (OrderItem item : existingOrder.getItems()) {
            orderItems.put(item.getProductId(), item.getQuantity());
        }
        
        return requestItems.equals(orderItems);
    }
}