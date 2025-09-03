package com.promoquoter.controller;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.service.PromotionService;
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
public class PromotionController {

    private final PromotionService promotionService;

    @Autowired
    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    /**
     * Create a new promotion
     */
    @PostMapping
    public ResponseEntity<Promotion> createPromotion(@Valid @RequestBody PromotionRequest request) {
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