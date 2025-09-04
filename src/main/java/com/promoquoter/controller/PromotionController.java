package com.promoquoter.controller;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.service.PromotionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for promotion management
 */
@RestController
@RequestMapping("/promotions")
@Tag(name = "Promotions", description = "Promotion management operations for creating pluggable discount rules")
public class PromotionController {

    private final PromotionService promotionService;

    @Autowired
    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    /**
     * Create a new promotion
     */
    @Operation(
        summary = "Create a new promotion",
        description = "Creates a new pluggable promotion rule. Supports PERCENT_OFF_CATEGORY and BUY_X_GET_Y promotion types. " +
                     "Promotions are applied in priority order during cart calculations."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Promotion created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Promotion.class),
                examples = @ExampleObject(
                    name = "Created Promotion",
                    value = """
                        {
                          "id": "promo-123e4567-e89b-12d3-a456-426614174000",
                          "type": "PERCENT_OFF_CATEGORY",
                          "parameters": {
                            "category": "ELECTRONICS",
                            "percentage": 10.0
                          },
                          "active": true,
                          "priority": 1,
                          "version": 1
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid promotion data",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Validation Error",
                    value = """
                        {
                          "error": "Validation Failed",
                          "fieldErrors": {
                            "type": "Promotion type is required",
                            "parameters": "Parameters are required"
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
    public ResponseEntity<Promotion> createPromotion(
        @Parameter(
            description = "Promotion data to create",
            required = true,
            content = @Content(
                examples = {
                    @ExampleObject(
                        name = "Percent Off Category",
                        description = "10% discount on Electronics category",
                        value = """
                            {
                              "type": "PERCENT_OFF_CATEGORY",
                              "parameters": {
                                "category": "ELECTRONICS",
                                "percentage": 10.0
                              },
                              "active": true,
                              "priority": 1
                            }
                            """
                    ),
                    @ExampleObject(
                        name = "Buy X Get Y",
                        description = "Buy 2 get 1 free for a specific product",
                        value = """
                            {
                              "type": "BUY_X_GET_Y",
                              "parameters": {
                                "productId": "123e4567-e89b-12d3-a456-426614174000",
                                "buyQuantity": 2,
                                "getQuantity": 1
                              },
                              "active": true,
                              "priority": 2
                            }
                            """
                    )
                }
            )
        )
        @Valid @RequestBody PromotionRequest request) {
        Promotion promotion = promotionService.createPromotion(
            request.getType(),
            request.getParameters(),
            request.getActive() != null ? request.getActive() : true,
            request.getPriority() != null ? request.getPriority() : 0
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(promotion);
    }

    /**
     * Request DTO for creating promotions
     */
    public static class PromotionRequest {
        @NotNull(message = "Promotion type is required")
        private PromotionType type;

        @NotNull(message = "Parameters are required")
        private Map<String, Object> parameters;

        private Boolean active;
        private Integer priority;

        // Default constructor
        public PromotionRequest() {}

        // Constructor
        public PromotionRequest(PromotionType type, Map<String, Object> parameters, Boolean active, Integer priority) {
            this.type = type;
            this.parameters = parameters;
            this.active = active;
            this.priority = priority;
        }

        // Getters and setters
        public PromotionType getType() {
            return type;
        }

        public void setType(PromotionType type) {
            this.type = type;
        }

        public Map<String, Object> getParameters() {
            return parameters;
        }

        public void setParameters(Map<String, Object> parameters) {
            this.parameters = parameters;
        }

        public Boolean getActive() {
            return active;
        }

        public void setActive(Boolean active) {
            this.active = active;
        }

        public Integer getPriority() {
            return priority;
        }

        public void setPriority(Integer priority) {
            this.priority = priority;
        }
    }
}