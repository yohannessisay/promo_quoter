package com.promoquoter.promotion;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromotionRuleFactoryTest {

    @Mock
    private PromotionRule percentOffRule;

    @Mock
    private PromotionRule buyXGetYRule;

    @Mock
    private PromotionRule unsupportedRule;

    private PromotionRuleFactory factory;

    @BeforeEach
    void setUp() {
        // Setup mock rules to support specific promotion types
        when(percentOffRule.isApplicable(any(Promotion.class))).thenAnswer(invocation -> {
            Promotion promotion = invocation.getArgument(0);
            return promotion.getType() == PromotionType.PERCENT_OFF_CATEGORY && promotion.getActive();
        });

        when(buyXGetYRule.isApplicable(any(Promotion.class))).thenAnswer(invocation -> {
            Promotion promotion = invocation.getArgument(0);
            return promotion.getType() == PromotionType.BUY_X_GET_Y && promotion.getActive();
        });

        when(unsupportedRule.isApplicable(any(Promotion.class))).thenReturn(false);

        List<PromotionRule> rules = List.of(percentOffRule, buyXGetYRule, unsupportedRule);
        factory = new PromotionRuleFactory(rules);
    }

    @Test
    void createRule_WithPercentOffCategoryPromotion_ShouldReturnCorrectRule() {
        // Given
        Promotion promotion = createPromotion(PromotionType.PERCENT_OFF_CATEGORY);

        // When
        PromotionRule result = factory.createRule(promotion);

        // Then
        assertThat(result).isSameAs(percentOffRule);
    }

    @Test
    void createRule_WithBuyXGetYPromotion_ShouldReturnCorrectRule() {
        // Given
        Promotion promotion = createPromotion(PromotionType.BUY_X_GET_Y);

        // When
        PromotionRule result = factory.createRule(promotion);

        // Then
        assertThat(result).isSameAs(buyXGetYRule);
    }

    @Test
    void createRule_WithNullPromotion_ShouldReturnNull() {
        // When
        PromotionRule result = factory.createRule(null);

        // Then
        assertThat(result).isNull();
    }

    @Test
    void createRule_WithPromotionWithNullType_ShouldReturnNull() {
        // Given
        Promotion promotion = new Promotion();
        promotion.setType(null);
        promotion.setActive(true);

        // When
        PromotionRule result = factory.createRule(promotion);

        // Then
        assertThat(result).isNull();
    }

    @Test
    void getAllRules_ShouldReturnAllRegisteredRules() {
        // When
        List<PromotionRule> result = factory.getAllRules();

        // Then
        assertThat(result).hasSize(2); // Only supported rules should be registered
        assertThat(result).containsExactlyInAnyOrder(percentOffRule, buyXGetYRule);
    }

    @Test
    void hasRuleForType_WithSupportedType_ShouldReturnTrue() {
        // When & Then
        assertThat(factory.hasRuleForType(PromotionType.PERCENT_OFF_CATEGORY)).isTrue();
        assertThat(factory.hasRuleForType(PromotionType.BUY_X_GET_Y)).isTrue();
    }

    @Test
    void hasRuleForType_WithNullType_ShouldReturnFalse() {
        // When & Then
        assertThat(factory.hasRuleForType(null)).isFalse();
    }

    @Test
    void constructor_WithEmptyRulesList_ShouldCreateEmptyFactory() {
        // Given
        PromotionRuleFactory emptyFactory = new PromotionRuleFactory(List.of());

        // When
        List<PromotionRule> rules = emptyFactory.getAllRules();

        // Then
        assertThat(rules).isEmpty();
    }

    @Test
    void constructor_WithUnsupportedRulesOnly_ShouldCreateEmptyFactory() {
        // Given
        PromotionRuleFactory factoryWithUnsupportedRules = new PromotionRuleFactory(List.of(unsupportedRule));

        // When
        List<PromotionRule> rules = factoryWithUnsupportedRules.getAllRules();

        // Then
        assertThat(rules).isEmpty();
    }

    @Test
    void createRule_WithUnsupportedPromotionType_ShouldReturnNull() {
        // Given - Create a factory with only unsupported rules
        PromotionRuleFactory factoryWithUnsupportedRules = new PromotionRuleFactory(List.of(unsupportedRule));
        Promotion promotion = createPromotion(PromotionType.PERCENT_OFF_CATEGORY);

        // When
        PromotionRule result = factoryWithUnsupportedRules.createRule(promotion);

        // Then
        assertThat(result).isNull();
    }

    @Test
    void constructor_ShouldHandleRulesWithSameType() {
        // Given - Two rules that support the same promotion type
        PromotionRule anotherPercentOffRule = mock(PromotionRule.class);
        when(anotherPercentOffRule.isApplicable(any(Promotion.class))).thenAnswer(invocation -> {
            Promotion promotion = invocation.getArgument(0);
            return promotion.getType() == PromotionType.PERCENT_OFF_CATEGORY && promotion.getActive();
        });

        // When - Create factory with duplicate rule types (should keep one)
        PromotionRuleFactory factoryWithDuplicates = new PromotionRuleFactory(
                List.of(percentOffRule, anotherPercentOffRule, buyXGetYRule)
        );

        // Then - Should have only one rule per type
        assertThat(factoryWithDuplicates.getAllRules()).hasSize(2);
        assertThat(factoryWithDuplicates.hasRuleForType(PromotionType.PERCENT_OFF_CATEGORY)).isTrue();
        assertThat(factoryWithDuplicates.hasRuleForType(PromotionType.BUY_X_GET_Y)).isTrue();
    }

    @Test
    void createRule_MultipleCalls_ShouldReturnSameInstance() {
        // Given
        Promotion promotion1 = createPromotion(PromotionType.PERCENT_OFF_CATEGORY);
        Promotion promotion2 = createPromotion(PromotionType.PERCENT_OFF_CATEGORY);

        // When
        PromotionRule result1 = factory.createRule(promotion1);
        PromotionRule result2 = factory.createRule(promotion2);

        // Then - Should return the same rule instance for the same type
        assertThat(result1).isSameAs(result2);
        assertThat(result1).isSameAs(percentOffRule);
    }

    private Promotion createPromotion(PromotionType type) {
        Promotion promotion = new Promotion();
        promotion.setType(type);
        promotion.setActive(true);
        return promotion;
    }
}