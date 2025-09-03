package com.promoquoter.repository;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class PromotionRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PromotionRepository promotionRepository;

    @Test
    void testSaveAndFindPromotion() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        parameters.put("discountPercentage", 10.0);

        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        Promotion saved = promotionRepository.save(promotion);
        
        assertNotNull(saved.getId());
        assertEquals(PromotionType.PERCENT_OFF_CATEGORY, saved.getType());
        assertEquals(parameters, saved.getParameters());
        assertTrue(saved.getActive());
        assertEquals(1, saved.getPriority());
    }

    @Test
    void testFindActivePromotionsByPriority() {
        // Create promotions with different priorities
        Map<String, Object> params1 = new HashMap<>();
        params1.put("category", "ELECTRONICS");
        params1.put("discountPercentage", 10.0);
        Promotion promotion1 = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params1, true, 1);

        Map<String, Object> params2 = new HashMap<>();
        params2.put("category", "BOOKS");
        params2.put("discountPercentage", 15.0);
        Promotion promotion2 = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params2, true, 3);

        Map<String, Object> params3 = new HashMap<>();
        params3.put("productId", "123");
        params3.put("buyQuantity", 2);
        params3.put("getQuantity", 1);
        Promotion promotion3 = new Promotion(PromotionType.BUY_X_GET_Y, params3, true, 2);

        // Save promotions
        entityManager.persistAndFlush(promotion1);
        entityManager.persistAndFlush(promotion2);
        entityManager.persistAndFlush(promotion3);

        // Test finding active promotions by priority
        List<Promotion> activePromotions = promotionRepository.findActivePromotionsByPriority();

        assertEquals(3, activePromotions.size());
        // Should be ordered by priority DESC (3, 2, 1)
        assertEquals(3, activePromotions.get(0).getPriority());
        assertEquals(2, activePromotions.get(1).getPriority());
        assertEquals(1, activePromotions.get(2).getPriority());
    }

    @Test
    void testFindActivePromotionsByPriorityExcludesInactive() {
        // Create active and inactive promotions
        Map<String, Object> params1 = new HashMap<>();
        params1.put("category", "ELECTRONICS");
        params1.put("discountPercentage", 10.0);
        Promotion activePromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params1, true, 1);

        Map<String, Object> params2 = new HashMap<>();
        params2.put("category", "BOOKS");
        params2.put("discountPercentage", 15.0);
        Promotion inactivePromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params2, false, 2);

        entityManager.persistAndFlush(activePromotion);
        entityManager.persistAndFlush(inactivePromotion);

        List<Promotion> activePromotions = promotionRepository.findActivePromotionsByPriority();

        assertEquals(1, activePromotions.size());
        assertTrue(activePromotions.get(0).getActive());
        assertEquals(1, activePromotions.get(0).getPriority());
    }

    @Test
    void testFindActivePromotionsByTypeOrderByPriority() {
        // Create promotions of different types
        Map<String, Object> params1 = new HashMap<>();
        params1.put("category", "ELECTRONICS");
        params1.put("discountPercentage", 10.0);
        Promotion percentOff1 = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params1, true, 1);

        Map<String, Object> params2 = new HashMap<>();
        params2.put("category", "BOOKS");
        params2.put("discountPercentage", 15.0);
        Promotion percentOff2 = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params2, true, 3);

        Map<String, Object> params3 = new HashMap<>();
        params3.put("productId", "123");
        params3.put("buyQuantity", 2);
        params3.put("getQuantity", 1);
        Promotion buyXGetY = new Promotion(PromotionType.BUY_X_GET_Y, params3, true, 2);

        entityManager.persistAndFlush(percentOff1);
        entityManager.persistAndFlush(percentOff2);
        entityManager.persistAndFlush(buyXGetY);

        List<Promotion> percentOffPromotions = promotionRepository
                .findActivePromotionsByTypeOrderByPriority(PromotionType.PERCENT_OFF_CATEGORY);

        assertEquals(2, percentOffPromotions.size());
        assertEquals(PromotionType.PERCENT_OFF_CATEGORY, percentOffPromotions.get(0).getType());
        assertEquals(PromotionType.PERCENT_OFF_CATEGORY, percentOffPromotions.get(1).getType());
        // Should be ordered by priority DESC (3, 1)
        assertEquals(3, percentOffPromotions.get(0).getPriority());
        assertEquals(1, percentOffPromotions.get(1).getPriority());
    }

    @Test
    void testFindByActiveTrue() {
        // Create active and inactive promotions
        Map<String, Object> params1 = new HashMap<>();
        params1.put("category", "ELECTRONICS");
        Promotion activePromotion1 = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params1, true, 1);

        Map<String, Object> params2 = new HashMap<>();
        params2.put("category", "BOOKS");
        Promotion activePromotion2 = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, params2, true, 2);

        Map<String, Object> params3 = new HashMap<>();
        params3.put("productId", "123");
        Promotion inactivePromotion = new Promotion(PromotionType.BUY_X_GET_Y, params3, false, 3);

        entityManager.persistAndFlush(activePromotion1);
        entityManager.persistAndFlush(activePromotion2);
        entityManager.persistAndFlush(inactivePromotion);

        List<Promotion> activePromotions = promotionRepository.findByActiveTrue();

        assertEquals(2, activePromotions.size());
        assertTrue(activePromotions.stream().allMatch(Promotion::getActive));
    }

    @Test
    void testPromotionVersioning() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "ELECTRONICS");
        parameters.put("discountPercentage", 10.0);

        Promotion promotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        
        Promotion saved = promotionRepository.save(promotion);
        assertNotNull(saved.getVersion());
        assertEquals(0L, saved.getVersion()); // Initial version should be 0
        
        // Flush to ensure the entity is persisted
        entityManager.flush();
        
        // Modify and save again
        saved.setPriority(2);
        Promotion updated = promotionRepository.save(saved);
        entityManager.flush();
        
        assertEquals(1L, updated.getVersion()); // Version should increment to 1
    }
}