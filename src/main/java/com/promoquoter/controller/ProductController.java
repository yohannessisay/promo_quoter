package com.promoquoter.controller;

import com.promoquoter.entity.Product;
import com.promoquoter.service.ProductService;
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
 * REST controller for product management operations.
 */
@RestController
@RequestMapping("/products")
@Tag(name = "Products", description = "Product management operations")
public class ProductController {

    private final ProductService productService;

    @Autowired
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Creates a new product.
     *
     * @param product the product data to create
     * @return ResponseEntity with created product and HTTP 201 status
     */
    @Operation(
        summary = "Create a new product",
        description = "Creates a new product with the provided details. " +
                     "The product ID will be auto-generated and should not be provided in the request."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Product created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Product.class),
                examples = @ExampleObject(
                    name = "Created Product",
                    value = """
                        {
                          "id": "123e4567-e89b-12d3-a456-426614174000",
                          "name": "Gaming Laptop",
                          "category": "ELECTRONICS",
                          "price": 1299.99,
                          "stock": 50,
                          "version": 1
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid product data",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Validation Error",
                    value = """
                        {
                          "error": "Validation Failed",
                          "fieldErrors": {
                            "name": "Product name is required",
                            "price": "Price must be greater than or equal to 0"
                          },
                          "timestamp": "2024-01-01T12:00:00Z",
                          "status": 400
                        }
                        """
                )
            )
        )
    })
    @PostMapping
    public ResponseEntity<Product> createProduct(
        @Parameter(
            description = "Product data to create (ID should not be provided)",
            required = true,
            content = @Content(
                examples = @ExampleObject(
                    name = "Sample Product",
                    value = """
                        {
                          "name": "Gaming Laptop",
                          "category": "ELECTRONICS",
                          "price": 1299.99,
                          "stock": 50
                        }
                        """
                )
            )
        )
        @Valid @RequestBody Product product) {
        Product createdProduct = productService.createProduct(product);
        return new ResponseEntity<>(createdProduct, HttpStatus.CREATED);
    }
}