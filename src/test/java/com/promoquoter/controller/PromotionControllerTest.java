package com.promoquoter.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.service.PromotionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({PromotionController.class, com.promoquoter.exception.GlobalExceptionHandler.class})
class PromotionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PromotionService promotionService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createPromotion_ValidPercentOffCategory_ReturnsCreated() throws Exception {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", new BigDecimal("10"));

        PromotionController.PromotionRequest request = new PromotionController.PromotionRequest(
            PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1
        );

        Promotion expectedPromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1);
        expectedPromotion.setId(UUID.randomUUID());
        when(promotionService.createPromotion(any(PromotionType.class), any(Map.class), any(Boolean.class), any(Integer.class)))
            .thenReturn(expectedPromotion);

        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PERCENT_OFF_CATEGORY"))
                .andExpect(jsonPath("$.parameters.category").value("ELECTRONICS"))
                .andExpect(jsonPath("$.parameters.percentage").value(10))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.priority").value(1));
    }

    @Test
    void createPromotion_ValidBuyXGetY_ReturnsCreated() throws Exception {
        // Arrange
        UUID productId = UUID.randomUUID();
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("productId", productId.toString());
        parameters.put("buyQuantity", 2);
        parameters.put("getQuantity", 1);

        PromotionController.PromotionRequest request = new PromotionController.PromotionRequest(
            PromotionType.BUY_X_GET_Y, parameters, true, 0
        );

        Promotion expectedPromotion = new Promotion(PromotionType.BUY_X_GET_Y, parameters, true, 0);
        expectedPromotion.setId(UUID.randomUUID());
        when(promotionService.createPromotion(any(PromotionType.class), any(Map.class), any(Boolean.class), any(Integer.class)))
            .thenReturn(expectedPromotion);

        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("BUY_X_GET_Y"))
                .andExpect(jsonPath("$.parameters.productId").value(productId.toString()))
                .andExpect(jsonPath("$.parameters.buyQuantity").value(2))
                .andExpect(jsonPath("$.parameters.getQuantity").value(1))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.priority").value(0));
    }

    @Test
    void createPromotion_DefaultValues_ReturnsCreated() throws Exception {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", new BigDecimal("15"));

        PromotionController.PromotionRequest request = new PromotionController.PromotionRequest();
        request.setType(PromotionType.PERCENT_OFF_CATEGORY);
        request.setParameters(parameters);
        // active and priority are null, should default to true and 0

        Promotion expectedPromotion = new Promotion(PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 0);
        expectedPromotion.setId(UUID.randomUUID());
        when(promotionService.createPromotion(any(PromotionType.class), any(Map.class), any(Boolean.class), any(Integer.class)))
            .thenReturn(expectedPromotion);

        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PERCENT_OFF_CATEGORY"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.priority").value(0));
    }

    @Test
    void createPromotion_MissingType_ReturnsBadRequest() throws Exception {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", ProductCategory.ELECTRONICS.name());
        parameters.put("percentage", new BigDecimal("10"));

        PromotionController.PromotionRequest request = new PromotionController.PromotionRequest();
        request.setParameters(parameters);
        // type is null

        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPromotion_MissingParameters_ReturnsBadRequest() throws Exception {
        // Arrange
        PromotionController.PromotionRequest request = new PromotionController.PromotionRequest();
        request.setType(PromotionType.PERCENT_OFF_CATEGORY);
        // parameters is null

        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPromotion_ServiceThrowsException_ReturnsBadRequest() throws Exception {
        // Arrange
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("category", "INVALID_CATEGORY");
        parameters.put("percentage", new BigDecimal("10"));

        PromotionController.PromotionRequest request = new PromotionController.PromotionRequest(
            PromotionType.PERCENT_OFF_CATEGORY, parameters, true, 1
        );

        when(promotionService.createPromotion(any(PromotionType.class), any(Map.class), any(Boolean.class), any(Integer.class)))
            .thenThrow(new IllegalArgumentException("Invalid category"));

        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid category"));
    }

    @Test
    void createPromotion_InvalidJson_ReturnsBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/promotions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid json}"))
                .andExpect(status().isBadRequest());
    }
}