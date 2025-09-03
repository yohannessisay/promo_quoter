package com.promoquoter.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoquoter.dto.CartRequest;
import com.promoquoter.dto.CartResponse;
import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import com.promoquoter.repository.ProductRepository;
import com.promoquoter.repository.PromotionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for CartController focusing on the complete quote flow.
 */
@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@TestPropertySource(locations = "classpath:application-test.properties")
@Transactional
class CartControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PromotionRepository promotionRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    private Product electronicsProduct;
    private Product clothingProduct;
    private Promotion categoryPromotion;
    private Promotion buyXGetYPromotion;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        
        // Create test products
        electronicsProduct = new Product();
        electronicsProduct.setName("Laptop");
        electronicsProduct.setCategory(ProductCategory.ELECTRONICS);
        electronicsProduct.setPrice(new BigDecimal("1000.00"));
        electronicsProduct.setStock(10);
        electronicsProduct = productRepository.save(electronicsProduct);

        clothingProduct = new Product();
        clothingProduct.setName("T-Shirt");
        clothingProduct.setCategory(ProductCategory.CLOTHING);
        clothingProduct.setPrice(new BigDecimal("25.00"));
        clothingProduct.setStock(20);
        clothingProduct = productRepository.save(clothingProduct);

        // Create test promotions
        categoryPromotion = new Promotion();
        categoryPromotion.setType(PromotionType.PERCENT_OFF_CATEGORY);
        categoryPromotion.setActive(true);
        categoryPromotion.setPriority(1);
        Map<String, Object> categoryParams = new HashMap<>();
        categoryParams.put("category", "ELECTRONICS");
        categoryParams.put("discountPercentage", 10);
        categoryPromotion.setParameters(categoryParams);
        categoryPromotion = promotionRepository.save(categoryPromotion);

        buyXGetYPromotion = new Promotion();
        buyXGetYPromotion.setType(PromotionType.BUY_X_GET_Y);
        buyXGetYPromotion.setActive(true);
        buyXGetYPromotion.setPriority(2);
        Map<String, Object> buyXGetYParams = new HashMap<>();
        buyXGetYParams.put("productId", clothingProduct.getId().toString());
        buyXGetYParams.put("buyQuantity", 2);
        buyXGetYParams.put("getQuantity", 1);
        buyXGetYPromotion.setParameters(buyXGetYParams);
        buyXGetYPromotion = promotionRepository.save(buyXGetYPromotion);
    }

    @Test
    void calculateQuote_WithValidSingleItem_ShouldReturnQuote() throws Exception {
        // Arrange
        CartRequest.CartItem item = new CartRequest.CartItem(electronicsProduct.getId(), 1);
        CartRequest request = new CartRequest(Arrays.asList(item));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].productId", is(electronicsProduct.getId().toString())))
                .andExpect(jsonPath("$.items[0].productName", is("Laptop")))
                .andExpect(jsonPath("$.items[0].quantity", is(1)))
                .andExpect(jsonPath("$.items[0].unitPrice", is(1000.00)))
                .andExpect(jsonPath("$.items[0].lineTotal", is(1000.00)))
                .andExpect(jsonPath("$.items[0].discountApplied", is(100.00)))
                .andExpect(jsonPath("$.items[0].finalLineTotal", is(900.00)))
                .andExpect(jsonPath("$.subtotal", is(1000.00)))
                .andExpect(jsonPath("$.totalDiscount", is(100.00)))
                .andExpect(jsonPath("$.finalTotal", is(900.00)))
                .andExpect(jsonPath("$.appliedPromotions", hasSize(1)))
                .andExpect(jsonPath("$.appliedPromotions[0].type", is("PERCENT_OFF_CATEGORY")))
                .andExpect(jsonPath("$.appliedPromotions[0].discountAmount", is(100.00)));
    }

    @Test
    void calculateQuote_WithMultipleItems_ShouldReturnQuoteWithPromotions() throws Exception {
        // Arrange
        CartRequest.CartItem electronicsItem = new CartRequest.CartItem(electronicsProduct.getId(), 1);
        CartRequest.CartItem clothingItem = new CartRequest.CartItem(clothingProduct.getId(), 3);
        CartRequest request = new CartRequest(Arrays.asList(electronicsItem, clothingItem));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                // Electronics item with 10% discount
                .andExpect(jsonPath("$.items[0].productId", is(electronicsProduct.getId().toString())))
                .andExpect(jsonPath("$.items[0].finalLineTotal", is(900.00)))
                // Clothing item with buy 2 get 1 free
                .andExpect(jsonPath("$.items[1].productId", is(clothingProduct.getId().toString())))
                .andExpect(jsonPath("$.items[1].quantity", is(3)))
                .andExpect(jsonPath("$.items[1].lineTotal", is(75.00)))
                .andExpect(jsonPath("$.items[1].discountApplied", is(25.00)))
                .andExpect(jsonPath("$.items[1].finalLineTotal", is(50.00)))
                .andExpect(jsonPath("$.appliedPromotions", hasSize(2)));
    }

    @Test
    void calculateQuote_WithEmptyCart_ShouldReturnBadRequest() throws Exception {
        // Arrange
        CartRequest request = new CartRequest(Arrays.asList());

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")))
                .andExpect(jsonPath("$.fieldErrors.items", is("Items list cannot be empty")));
    }

    @Test
    void calculateQuote_WithNullItems_ShouldReturnBadRequest() throws Exception {
        // Arrange
        CartRequest request = new CartRequest();
        request.setItems(null);

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")))
                .andExpect(jsonPath("$.fieldErrors.items", is("Items list cannot be null")));
    }

    @Test
    void calculateQuote_WithInvalidProductId_ShouldReturnNotFound() throws Exception {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        CartRequest.CartItem item = new CartRequest.CartItem(nonExistentId, 1);
        CartRequest request = new CartRequest(Arrays.asList(item));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Product Not Found")))
                .andExpect(jsonPath("$.message", containsString(nonExistentId.toString())));
    }

    @Test
    void calculateQuote_WithZeroQuantity_ShouldReturnBadRequest() throws Exception {
        // Arrange
        CartRequest.CartItem item = new CartRequest.CartItem(electronicsProduct.getId(), 0);
        CartRequest request = new CartRequest(Arrays.asList(item));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")))
                .andExpect(jsonPath("$.fieldErrors['items[0].qty']", is("Quantity must be positive")));
    }

    @Test
    void calculateQuote_WithNegativeQuantity_ShouldReturnBadRequest() throws Exception {
        // Arrange
        CartRequest.CartItem item = new CartRequest.CartItem(electronicsProduct.getId(), -1);
        CartRequest request = new CartRequest(Arrays.asList(item));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")))
                .andExpect(jsonPath("$.fieldErrors['items[0].qty']", is("Quantity must be positive")));
    }

    @Test
    void calculateQuote_WithNullProductId_ShouldReturnBadRequest() throws Exception {
        // Arrange
        CartRequest.CartItem item = new CartRequest.CartItem(null, 1);
        CartRequest request = new CartRequest(Arrays.asList(item));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")))
                .andExpect(jsonPath("$.fieldErrors['items[0].productId']", is("Product ID cannot be null")));
    }

    @Test
    void calculateQuote_WithInvalidJson_ShouldReturnBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ invalid json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", is("Invalid JSON format")));
    }

    @Test
    void calculateQuote_WithNoPromotions_ShouldReturnBasePrice() throws Exception {
        // Arrange - disable all promotions
        categoryPromotion.setActive(false);
        buyXGetYPromotion.setActive(false);
        promotionRepository.save(categoryPromotion);
        promotionRepository.save(buyXGetYPromotion);

        CartRequest.CartItem item = new CartRequest.CartItem(electronicsProduct.getId(), 2);
        CartRequest request = new CartRequest(Arrays.asList(item));

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].lineTotal", is(2000.00)))
                .andExpect(jsonPath("$.items[0].discountApplied", is(0.00)))
                .andExpect(jsonPath("$.items[0].finalLineTotal", is(2000.00)))
                .andExpect(jsonPath("$.subtotal", is(2000.00)))
                .andExpect(jsonPath("$.totalDiscount", is(0.00)))
                .andExpect(jsonPath("$.finalTotal", is(2000.00)))
                .andExpect(jsonPath("$.appliedPromotions", hasSize(0)));
    }

    @Test
    void calculateQuote_WithCustomerSegment_ShouldProcessSuccessfully() throws Exception {
        // Arrange
        CartRequest.CartItem item = new CartRequest.CartItem(electronicsProduct.getId(), 1);
        CartRequest request = new CartRequest(Arrays.asList(item), "PREMIUM");

        // Act & Assert
        mockMvc.perform(post("/cart/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.finalTotal", is(900.00)));
    }
}