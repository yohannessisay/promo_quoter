package com.promoquoter.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PromotionTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testValidPromotion() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        parameters.put("discountPercentage", 10.0);

        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);

        Set<ConstraintViolation<Promotion>> violations = validator.validate(promotion);
        assertTrue(violations.isEmpty());
    }

    @Test
    void testPromotionWithNullType() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");

        Promotion promotion = new Promotion(null, parameters, true, 1);

        Set<ConstraintViolation<Promotion>> violations = validator.validate(promotion);
        assertFalse(violations.isEmpty());
        assertEquals(1, violations.size());
        assertTrue(violations.iterator().next().getMessage().contains("must not be null"));
    }

    @Test
    void testPromotionWithNullActive() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");

        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, null, 1);

        Set<ConstraintViolation<Promotion>> violations = validator.validate(promotion);
        assertFalse(violations.isEmpty());
        assertEquals(1, violations.size());
        assertTrue(violations.iterator().next().getMessage().contains("must not be null"));
    }

    @Test
    void testPromotionWithNullPriority() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");

        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, null);

        Set<ConstraintViolation<Promotion>> violations = validator.validate(promotion);
        assertFalse(violations.isEmpty());
        assertEquals(1, violations.size());
        assertTrue(violations.iterator().next().getMessage().contains("must not be null"));
    }

    @Test
    void testPromotionGettersAndSetters() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", "123");
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);

        Promotion promotion = new Promotion();
        promotion.setType(PromotionType.BUY_X_GET_Y);
        promotion.setParameters(parameters);
        promotion.setActive(false);
        promotion.setPriority(5);

        assertEquals(PromotionType.BUY_X_GET_Y, promotion.getType());
        assertEquals(parameters, promotion.getParameters());
        assertFalse(promotion.getActive());
        assertEquals(5, promotion.getPriority());
    }

    @Test
    void testPromotionDefaultValues() {
        Promotion promotion = new Promotion();
        assertNull(promotion.getId());
        assertNull(promotion.getType());
        assertNull(promotion.getParameters());
        assertTrue(promotion.getActive()); // Default value is true
        assertEquals(0, promotion.getPriority()); // Default value is 0
        assertNull(promotion.getVersion());
    }

    @Test
    void testPromotionConstructorWithParameters() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "BOOKS");
        parameters.put("discountPercentage", 15.0);

        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 3);

        assertEquals(PromotionType.PERCENT_OFF_CATEGORY, promotion.getType());
        assertEquals(parameters, promotion.getParameters());
        assertTrue(promotion.getActive());
        assertEquals(3, promotion.getPriority());
    }
}