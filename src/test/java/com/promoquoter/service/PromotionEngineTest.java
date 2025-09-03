package com.promoquoter.service;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.promotion.CartCalculation;
import com.promoquoter.promotion.PromotionRule;
import com.promoquoter.promotion.PromotionRuleFactory;
import com.promoquoter.repository.PromotionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromotionEngineTest {

    @Mock
    private PromotionRepository promotionRepository;

    @Mock
    private PromotionRuleFactory ruleFactory;

    @Mock
    private PromotionRule mockRule1;

    @Mock
    private PromotionRule mockRule2;

    private PromotionEngine promotionEngine;

    @BeforeEach
    void setUp() {
        promotionEngine = new PromotionEngine(promotionRepository, ruleFactory);
    }

    @Test
    void applyPromotions_WithNullCalculation_ShouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> promotionEngine.applyPromotions(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cart calculation cannot be null");
    }

    @Test
    void applyPromotions_WithNoActivePromotions_ShouldReturnOriginalCalculation() {
        // Given
        CartCalculation calculation = createTestCartCalculation();
        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(Collections.emptyList());

        // When
        CartCalculation result = promotionEngine.applyPromotions(calculation);

        // Then
        assertThat(result).isSameAs(calculation);
        verify(promotionRepository).findActivePromotionsByPriority();
        verifyNoInteractions(ruleFactory);
    }

    @Test
    void applyPromotions_WithSinglePromotion_ShouldApplyRule() {
        // Given
        CartCalculation calculation = createTestCartCalculation();
        CartCalculation modifiedCalculation = createTestCartCalculation();
        
        Promotion promotion = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 1);
        List<Promotion> promotions = List.of(promotion);

        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(promotions);
        when(ruleFactory.createRule(promotion)).thenReturn(mockRule1);
        when(mockRule1.isApplicable(promotion)).thenReturn(true);
        when(mockRule1.apply(calculation, promotion)).thenReturn(modifiedCalculation);

        // When
        CartCalculation result = promotionEngine.applyPromotions(calculation);

        // Then
        assertThat(result).isSameAs(modifiedCalculation);
        verify(ruleFactory).createRule(promotion);
        verify(mockRule1).isApplicable(promotion);
        verify(mockRule1).apply(calculation, promotion);
    }

    @Test
    void applyPromotions_WithMultiplePromotions_ShouldApplyInOrder() {
        // Given
        CartCalculation calculation = createTestCartCalculation();
        CartCalculation afterFirstRule = createTestCartCalculation();
        CartCalculation afterSecondRule = createTestCartCalculation();
        
        Promotion promotion1 = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 2); // Higher priority
        Promotion promotion2 = createTestPromotion(PromotionType.BUY_X_GET_Y, 1); // Lower priority
        List<Promotion> promotions = List.of(promotion1, promotion2); // Already ordered by priority

        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(promotions);
        
        when(ruleFactory.createRule(promotion1)).thenReturn(mockRule1);
        when(mockRule1.isApplicable(promotion1)).thenReturn(true);
        when(mockRule1.apply(calculation, promotion1)).thenReturn(afterFirstRule);
        
        when(ruleFactory.createRule(promotion2)).thenReturn(mockRule2);
        when(mockRule2.isApplicable(promotion2)).thenReturn(true);
        when(mockRule2.apply(afterFirstRule, promotion2)).thenReturn(afterSecondRule);

        // When
        CartCalculation result = promotionEngine.applyPromotions(calculation);

        // Then
        assertThat(result).isSameAs(afterSecondRule);
        
        // Verify order of execution
        var inOrder = inOrder(mockRule1, mockRule2);
        inOrder.verify(mockRule1).apply(calculation, promotion1);
        inOrder.verify(mockRule2).apply(afterFirstRule, promotion2);
    }

    @Test
    void applyPromotions_WithNonApplicableRule_ShouldSkipRule() {
        // Given
        CartCalculation calculation = createTestCartCalculation();
        Promotion promotion = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 1);
        List<Promotion> promotions = List.of(promotion);

        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(promotions);
        when(ruleFactory.createRule(promotion)).thenReturn(mockRule1);
        when(mockRule1.isApplicable(promotion)).thenReturn(false);

        // When
        CartCalculation result = promotionEngine.applyPromotions(calculation);

        // Then
        assertThat(result).isSameAs(calculation);
        verify(mockRule1).isApplicable(promotion);
        verify(mockRule1, never()).apply(any(), any());
    }

    @Test
    void applyPromotions_WithNullRule_ShouldSkipRule() {
        // Given
        CartCalculation calculation = createTestCartCalculation();
        Promotion promotion = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 1);
        List<Promotion> promotions = List.of(promotion);

        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(promotions);
        when(ruleFactory.createRule(promotion)).thenReturn(null);

        // When
        CartCalculation result = promotionEngine.applyPromotions(calculation);

        // Then
        assertThat(result).isSameAs(calculation);
        verify(ruleFactory).createRule(promotion);
    }

    @Test
    void loadActivePromotions_ShouldReturnPromotionsFromRepository() {
        // Given
        List<Promotion> expectedPromotions = List.of(
                createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 2),
                createTestPromotion(PromotionType.BUY_X_GET_Y, 1)
        );
        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(expectedPromotions);

        // When
        List<Promotion> result = promotionEngine.loadActivePromotions();

        // Then
        assertThat(result).isEqualTo(expectedPromotions);
        verify(promotionRepository).findActivePromotionsByPriority();
    }

    @Test
    void applySpecificPromotions_WithNullCalculation_ShouldThrowException() {
        // Given
        List<Promotion> promotions = List.of(createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 1));

        // When & Then
        assertThatThrownBy(() -> promotionEngine.applySpecificPromotions(null, promotions))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cart calculation cannot be null");
    }

    @Test
    void applySpecificPromotions_WithNullPromotions_ShouldReturnOriginalCalculation() {
        // Given
        CartCalculation calculation = createTestCartCalculation();

        // When
        CartCalculation result = promotionEngine.applySpecificPromotions(calculation, null);

        // Then
        assertThat(result).isSameAs(calculation);
    }

    @Test
    void applySpecificPromotions_WithEmptyPromotions_ShouldReturnOriginalCalculation() {
        // Given
        CartCalculation calculation = createTestCartCalculation();

        // When
        CartCalculation result = promotionEngine.applySpecificPromotions(calculation, Collections.emptyList());

        // Then
        assertThat(result).isSameAs(calculation);
    }

    @Test
    void applySpecificPromotions_WithActivePromotions_ShouldApplyRules() {
        // Given
        CartCalculation calculation = createTestCartCalculation();
        CartCalculation modifiedCalculation = createTestCartCalculation();
        
        Promotion activePromotion = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 1);
        activePromotion.setActive(true);
        
        Promotion inactivePromotion = createTestPromotion(PromotionType.BUY_X_GET_Y, 1);
        inactivePromotion.setActive(false);
        
        List<Promotion> promotions = List.of(activePromotion, inactivePromotion);

        when(ruleFactory.createRule(activePromotion)).thenReturn(mockRule1);
        when(mockRule1.isApplicable(activePromotion)).thenReturn(true);
        when(mockRule1.apply(calculation, activePromotion)).thenReturn(modifiedCalculation);

        // When
        CartCalculation result = promotionEngine.applySpecificPromotions(calculation, promotions);

        // Then
        assertThat(result).isSameAs(modifiedCalculation);
        verify(ruleFactory).createRule(activePromotion);
        verify(ruleFactory, never()).createRule(inactivePromotion);
        verify(mockRule1).apply(calculation, activePromotion);
    }

    @Test
    void applyPromotions_WithComplexScenario_ShouldHandleAllCases() {
        // Given - Complex scenario with multiple promotions, some applicable, some not
        CartCalculation calculation = createTestCartCalculation();
        CartCalculation afterRule1 = createTestCartCalculation();
        CartCalculation finalResult = createTestCartCalculation();
        
        Promotion promotion1 = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 3); // Applicable
        Promotion promotion2 = createTestPromotion(PromotionType.BUY_X_GET_Y, 2); // Not applicable
        Promotion promotion3 = createTestPromotion(PromotionType.PERCENT_OFF_CATEGORY, 1); // Applicable
        
        List<Promotion> promotions = List.of(promotion1, promotion2, promotion3);

        when(promotionRepository.findActivePromotionsByPriority()).thenReturn(promotions);
        
        // Setup for promotion1 (applicable)
        when(ruleFactory.createRule(promotion1)).thenReturn(mockRule1);
        when(mockRule1.isApplicable(promotion1)).thenReturn(true);
        when(mockRule1.apply(calculation, promotion1)).thenReturn(afterRule1);
        
        // Setup for promotion2 (not applicable)
        when(ruleFactory.createRule(promotion2)).thenReturn(mockRule2);
        when(mockRule2.isApplicable(promotion2)).thenReturn(false);
        
        // Setup for promotion3 (applicable)
        when(ruleFactory.createRule(promotion3)).thenReturn(mockRule1); // Same rule type
        when(mockRule1.isApplicable(promotion3)).thenReturn(true);
        when(mockRule1.apply(afterRule1, promotion3)).thenReturn(finalResult);

        // When
        CartCalculation result = promotionEngine.applyPromotions(calculation);

        // Then
        assertThat(result).isSameAs(finalResult);
        
        // Verify all interactions
        verify(mockRule1).apply(calculation, promotion1);
        verify(mockRule2, never()).apply(any(), any()); // Should not be called for non-applicable rule
        verify(mockRule1).apply(afterRule1, promotion3);
    }

    private CartCalculation createTestCartCalculation() {
        Product product = new Product("Test Product", ProductCategory.ELECTRONICS, new BigDecimal("10.00"), 100);
        product.setId(UUID.randomUUID());
        
        CartCalculation calculation = new CartCalculation();
        CartCalculation.LineItem item = new CartCalculation.LineItem(
                product.getId(), 
                product.getName(), 
                2, 
                product.getPrice(),
                product
        );
        calculation.getItems().add(item);
        
        return calculation;
    }

    private Promotion createTestPromotion(PromotionType type, int priority) {
        Promotion promotion = new Promotion();
        promotion.setId(UUID.randomUUID());
        promotion.setType(type);
        promotion.setActive(true);
        promotion.setPriority(priority);
        
        Map<String, Object> parameters = new HashMap<>();
        if (type == PromotionType.PERCENT_OFF_CATEGORY) {
            parameters.put("category", "ELECTRONICS");
            parameters.put("discountPercentage", 10);
        } else if (type == PromotionType.BUY_X_GET_Y) {
            parameters.put("productId", UUID.randomUUID().toString());
            parameters.put("buyQuantity", 2);
            parameters.put("getQuantity", 1);
        }
        promotion.setParameters(parameters);
        
        return promotion;
    }
}