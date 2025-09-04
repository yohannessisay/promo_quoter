package com.promoquoter.service;

import com.promoquoter.entity.Product;
import com.promoquoter.exception.InsufficientStockException;
import com.promoquoter.exception.ProductNotFoundException;
import com.promoquoter.exception.StockReservationException;
import com.promoquoter.repository.ProductRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service for managing inventory operations including stock reservation and availability checking.
 * Uses optimistic locking to handle concurrent stock updates safely.
 */
@Service
public class InventoryService {

    private final ProductRepository productRepository;

    public InventoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Checks if the requested quantities are available for all products.
     *
     * @param productQuantities Map of product ID to requested quantity
     * @return true if all products have sufficient stock
     * @throws ProductNotFoundException if any product is not found
     */
    public boolean checkAvailability(Map<UUID, Integer> productQuantities) {
        for (Map.Entry<UUID, Integer> entry : productQuantities.entrySet()) {
            UUID productId = entry.getKey();
            Integer requestedQuantity = entry.getValue();
            
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new ProductNotFoundException(productId));
            
            if (product.getStock() < requestedQuantity) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reserves stock for multiple products atomically.
     * Uses optimistic locking to handle concurrent updates.
     *
     * @param productQuantities Map of product ID to quantity to reserve
     * @throws InsufficientStockException if any product has insufficient stock
     * @throws ProductNotFoundException if any product is not found
     * @throws StockReservationException if reservation fails due to concurrency
     */
    @Transactional
    public void reserveStock(Map<UUID, Integer> productQuantities) {
        // Two-phase approach: first fetch and check all products, then reserve all
        Map<UUID, Product> products = new HashMap<>();
        
        // Phase 1: Fetch all products and check availability
        for (Map.Entry<UUID, Integer> entry : productQuantities.entrySet()) {
            UUID productId = entry.getKey();
            Integer requestedQuantity = entry.getValue();
            
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new ProductNotFoundException(productId));
            
            if (product.getStock() < requestedQuantity) {
                throw new InsufficientStockException(productId, requestedQuantity, product.getStock());
            }
            
            products.put(productId, product);
        }
        
        // Phase 2: Reserve stock for all products (only if all checks passed)
        for (Map.Entry<UUID, Integer> entry : productQuantities.entrySet()) {
            UUID productId = entry.getKey();
            Integer requestedQuantity = entry.getValue();
            Product product = products.get(productId);
            
            product.setStock(product.getStock() - requestedQuantity);
            productRepository.save(product);
        }
    }

    /**
     * Reserves stock for a single product.
     *
     * @param productId ID of the product
     * @param quantity Quantity to reserve
     * @throws InsufficientStockException if product has insufficient stock
     * @throws ProductNotFoundException if product is not found
     * @throws StockReservationException if reservation fails due to concurrency
     */
    @Transactional
    public void reserveStock(UUID productId, Integer quantity) {
        reserveStock(Map.of(productId, quantity));
    }

    /**
     * Gets the current available stock for a product.
     *
     * @param productId ID of the product
     * @return Current stock quantity
     * @throws ProductNotFoundException if product is not found
     */
    public Integer getAvailableStock(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return product.getStock();
    }

    /**
     * Releases reserved stock back to inventory (for rollback scenarios).
     *
     * @param productQuantities Map of product ID to quantity to release
     * @throws ProductNotFoundException if any product is not found
     */
    @Transactional
    public void releaseStock(Map<UUID, Integer> productQuantities) {
        try {
            for (Map.Entry<UUID, Integer> entry : productQuantities.entrySet()) {
                UUID productId = entry.getKey();
                Integer quantityToRelease = entry.getValue();
                
                Product product = productRepository.findById(productId)
                        .orElseThrow(() -> new ProductNotFoundException(productId));
                
                product.setStock(product.getStock() + quantityToRelease);
                productRepository.save(product);
            }
        } catch (OptimisticLockingFailureException e) {
            throw new StockReservationException("Stock release failed due to concurrent modification. Please retry.", e);
        }
    }
}