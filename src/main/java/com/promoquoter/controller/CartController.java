package com.promoquoter.controller;

import com.promoquoter.dto.CartConfirmResponse;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Cart", description = "Cart operations for pricing and order confirmation")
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
    @Operation(
        summary = "Calculate cart quote",
        description = "Calculates the total price for cart items with applied promotions. " +
                     "Returns itemized breakdown showing original prices, discounts, and final totals."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Quote calculated successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CartResponse.class),
                examples = @ExampleObject(
                    name = "Sample Quote Response",
                    value = """
                        {
                          "items": [
                            {
                              "productId": "123e4567-e89b-12d3-a456-426614174000",
                              "productName": "Laptop",
                              "quantity": 2,
                              "unitPrice": 999.99,
                              "totalPrice": 1999.98,
                              "appliedPromotions": ["ELECTRONICS_10_OFF"]
                            }
                          ],
                          "subtotal": 1999.98,
                          "totalDiscount": 199.99,
                          "finalTotal": 1799.99,
                          "appliedPromotions": [
                            {
                              "id": "promo-1",
                              "type": "PERCENT_OFF_CATEGORY",
                              "description": "10% off Electronics",
                              "discountAmount": 199.99
                            }
                          ]
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request data",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Validation Error",
                    value = """
                        {
                          "error": "Validation Failed",
                          "message": "Invalid input data",
                          "fieldErrors": {
                            "items[0].qty": "Quantity must be positive"
                          },
                          "timestamp": "2024-01-01T12:00:00Z",
                          "status": 400
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Product not found",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Product Not Found",
                    value = """
                        {
                          "productId": "123e4567-e89b-12d3-a456-426614174000",
                          "error": "Product not found",
                          "message": "Product not found with ID: 123e4567-e89b-12d3-a456-426614174000",
                          "timestamp": "2024-01-01T12:00:00Z",
                          "status": 404
                        }
                        """
                )
            )
        )
    })
    @PostMapping("/quote")
    public ResponseEntity<CartResponse> calculateQuote(
        @Parameter(
            description = "Cart request with items to quote",
            required = true,
            content = @Content(
                examples = @ExampleObject(
                    name = "Sample Cart Request",
                    value = """
                        {
                          "items": [
                            {
                              "productId": "123e4567-e89b-12d3-a456-426614174000",
                              "qty": 2
                            },
                            {
                              "productId": "987fcdeb-51a2-43d1-9f12-123456789abc",
                              "qty": 1
                            }
                          ],
                          "customerSegment": "REGULAR"
                        }
                        """
                )
            )
        )
        @Valid @RequestBody CartRequest cartRequest) {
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
    @Operation(
        summary = "Confirm cart purchase",
        description = "Confirms the cart purchase by reserving inventory atomically and creating an order. " +
                     "Requires an Idempotency-Key header to prevent duplicate orders. " +
                     "Uses optimistic locking to handle concurrent stock updates safely."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Cart confirmed successfully, order created",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CartConfirmResponse.class),
                examples = @ExampleObject(
                    name = "Successful Confirmation",
                    value = """
                        {
                          "orderId": "ORD-123e4567-e89b-12d3-a456-426614174000",
                          "finalTotal": 1799.99,
                          "reservedItems": [
                            {
                              "productId": "123e4567-e89b-12d3-a456-426614174000",
                              "productName": "Laptop",
                              "quantity": 2,
                              "unitPrice": 999.99,
                              "totalPrice": 1799.99
                            }
                          ],
                          "appliedPromotions": [
                            {
                              "id": "promo-1",
                              "type": "PERCENT_OFF_CATEGORY",
                              "description": "10% off Electronics",
                              "discountAmount": 199.99
                            }
                          ],
                          "timestamp": "2024-01-01T12:00:00Z"
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request or missing Idempotency-Key",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Missing Idempotency Key",
                    value = """
                        {
                          "error": "Idempotency-Key header is required",
                          "message": "Idempotency-Key header is required",
                          "timestamp": "2024-01-01T12:00:00Z",
                          "status": 400
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Insufficient stock available",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Insufficient Stock",
                    value = """
                        {
                          "productId": "123e4567-e89b-12d3-a456-426614174000",
                          "availableStock": 1,
                          "requestedQuantity": 2,
                          "error": "Insufficient stock",
                          "message": "Insufficient stock for product 123e4567-e89b-12d3-a456-426614174000. Requested: 2, Available: 1",
                          "timestamp": "2024-01-01T12:00:00Z",
                          "status": 409
                        }
                        """
                )
            )
        )
    })
    @PostMapping("/confirm")
    public ResponseEntity<CartConfirmResponse> confirmCart(
            @Parameter(
                description = "Cart request with items to confirm",
                required = true,
                content = @Content(
                    examples = @ExampleObject(
                        name = "Sample Confirm Request",
                        value = """
                            {
                              "items": [
                                {
                                  "productId": "123e4567-e89b-12d3-a456-426614174000",
                                  "qty": 2
                                }
                              ],
                              "customerSegment": "REGULAR"
                            }
                            """
                    )
                )
            )
            @Valid @RequestBody CartRequest cartRequest,
            @Parameter(
                description = "Unique key to ensure idempotent operations and prevent duplicate orders",
                required = true,
                example = "client-request-123"
            )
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