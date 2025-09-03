package com.promoquoter.controller;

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
}