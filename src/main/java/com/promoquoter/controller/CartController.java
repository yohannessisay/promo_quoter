package com.promoquoter.controller;

import com.promoquoter.dto.CartConfirmResponse;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.service.CartService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for cart operations including quote calculations and confirmations.
 */
@RestController
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    @Autowired
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    /**
     * Calculate a quote for the given cart items.
     * Returns itemized price breakdown with applied promotions.
     * 
     * @param cartRequest The cart request containing items to quote
     * @return CartResponse with pricing details and applied promotions
     */
    @PostMapping("/quote")
    public ResponseEntity<CartResponse> calculateQuote(@Valid @RequestBody CartRequest cartRequest) {
        CartResponse response = cartService.calculateQuote(cartRequest);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Confirm a cart purchase by reserving inventory and creating an order.
     * Handles idempotency through the Idempotency-Key header to prevent duplicate orders.
     * 
     * @param cartRequest The cart request containing items to confirm
     * @param idempotencyKey Optional idempotency key from header to prevent duplicate processing
     * @return CartConfirmResponse with order ID, final price, and reserved items
     */
    @PostMapping("/confirm")
    public ResponseEntity<CartConfirmResponse> confirmCart(
            @Valid @RequestBody CartRequest cartRequest,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        
        // Validate idempotency key is provided
        if (idempotencyKey == null) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }
        if (idempotencyKey.trim().isEmpty()) {
            throw new IllegalArgumentException("Idempotency-Key header cannot be empty");
        }
        
        // Normalize idempotency key
        String normalizedKey = idempotencyKey.trim();
        
        CartConfirmResponse response = cartService.confirmCart(cartRequest, normalizedKey);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}