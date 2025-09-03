package com.promoquoter.service;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.repository.PromotionRepository;
import com.promoquoter.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromotionServiceTest {

    @Mock
    private PromotionRepository promotionRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private PromotionService promotionService;

    private UUID testProductId;

    @BeforeEach
    void setUp() {
        testProductId = UUID.randomUUID();
    }

    @Test
    void createPromotion_ValidPercentOffCategory_Success() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", new BigDecimal("10"));

        Promotion expectedPromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        when(promotionRepository.save(any(Promotion.class))).thenReturn(expectedPromotion);

        // Act
        Promotion result = promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);

        // Assert
        assertNotNull(result);
        assertEquals(PromotionType.PERCENT_OFF_CATEGORY, result.getType());
        assertEquals(parameters, result.getParameters());
        assertTrue(result.getActive());
        assertEquals(1, result.getPriority());
        verify(promotionRepository).save(any(Promotion.class));
    }

    @Test
    void createPromotion_ValidBuyXGetY_Success() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);

        when(productRepository.existsById(testProductId)).thenReturn(true);
        
        Promotion expectedPromotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 0);
        when(promotionRepository.save(any(Promotion.class))).thenReturn(expectedPromotion);

        // Act
        Promotion result = promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0);

        // Assert
        assertNotNull(result);
        assertEquals(PromotionType.BUY_X_GET_Y, result.getType());
        verify(productRepository).existsById(testProductId);
        verify(promotionRepository).save(any(Promotion.class));
    }

    @Test
    void createPromotion_NullParameters_ThrowsException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, null, true, 0)
        );
        assertEquals("Promotion parameters cannot be null or empty", exception.getMessage());
    }

    @Test
    void createPromotion_EmptyParameters_ThrowsException() {
        // Arrange
        Map<String, Object> emptyParameters = new HashMap<>();

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, emptyParameters, true, 0)
        );
        assertEquals("Promotion parameters cannot be null or empty", exception.getMessage());
    }

    @Test
    void validatePercentOffCategory_MissingCategory_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("percentage", new BigDecimal("10"));

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0)
        );
        assertEquals("Category parameter is required for PERCENT_OFF_CATEGORY promotion", exception.getMessage());
    }

    @Test
    void validatePercentOffCategory_InvalidCategory_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "INVALID_CATEGORY");
        parameters.put("percentage", new BigDecimal("10"));

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Invalid category: INVALID_CATEGORY"));
    }

    @Test
    void validatePercentOffCategory_MissingPercentage_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0)
        );
        assertEquals("Percentage parameter is required for PERCENT_OFF_CATEGORY promotion", exception.getMessage());
    }

    @Test
    void validatePercentOffCategory_InvalidPercentageFormat_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", "invalid");

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Invalid percentage format"));
    }

    @Test
    void validatePercentOffCategory_NegativePercentage_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", new BigDecimal("-5"));

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Percentage must be between 0 and 100"));
    }

    @Test
    void validatePercentOffCategory_PercentageOver100_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", new BigDecimal("150"));

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Percentage must be between 0 and 100"));
    }

    @Test
    void validateBuyXGetY_MissingProductId_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertEquals("ProductId parameter is required for BUY_X_GET_Y promotion", exception.getMessage());
    }

    @Test
    void validateBuyXGetY_InvalidProductIdFormat_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", "invalid-uuid");
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Invalid productId format"));
    }

    @Test
    void validateBuyXGetY_ProductNotExists_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);

        when(productRepository.existsById(testProductId)).thenReturn(false);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Product with id " + testProductId + " does not exist"));
    }

    @Test
    void validateBuyXGetY_MissingBuyQuantity_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("getQuantity", 1);

        when(productRepository.existsById(testProductId)).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertEquals("BuyQuantity parameter is required for BUY_X_GET_Y promotion", exception.getMessage());
    }

    @Test
    void validateBuyXGetY_InvalidBuyQuantityFormat_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", "invalid");
        parameters.put("getQuantity", 1);

        when(productRepository.existsById(testProductId)).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Invalid buyQuantity format"));
    }

    @Test
    void validateBuyXGetY_NegativeBuyQuantity_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", -1);
        parameters.put("getQuantity", 1);

        when(productRepository.existsById(testProductId)).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("BuyQuantity must be positive"));
    }

    @Test
    void validateBuyXGetY_MissingGetQuantity_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", 2);

        when(productRepository.existsById(testProductId)).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertEquals("GetQuantity parameter is required for BUY_X_GET_Y promotion", exception.getMessage());
    }

    @Test
    void validateBuyXGetY_InvalidGetQuantityFormat_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", "invalid");

        when(productRepository.existsById(testProductId)).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("Invalid getQuantity format"));
    }

    @Test
    void validateBuyXGetY_NegativeGetQuantity_ThrowsException() {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", testProductId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", -1);

        when(productRepository.existsById(testProductId)).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            promotionService.createPromotion(PromotionType.BUY_X_GET_Y, parameters, true, 0)
        );
        assertTrue(exception.getMessage().contains("GetQuantity must be positive"));
    }
}