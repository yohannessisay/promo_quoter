package com.promoquoter.repository;

import com.promoquoter.entity.IdempotencyKey;
import com.promoquoter.entity.Order;
import com.promoquoter.entity.OrderItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class OrderRepositoryTest {
    
    @Autowired
    private TestEntityManager entityManager;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Test
    void testSaveAndFindOrder() {
        // Given
        List<OrderItem> items = new ArrayList<>();
        items.add(new OrderItem(UUID.randomUUID(), "Product A", 2, new BigDecimal("10.00"), new BigDecimal("20.00")));
        
        Order order = new Order(new BigDecimal("20.00"), items);
        
        // When
        Order savedOrder = orderRepository.save(order);
        entityManager.flush();
        
        // Then
        assertNotNull(savedOrder.getId());
        Optional<Order> foundOrder = orderRepository.findById(savedOrder.getId());
        assertTrue(foundOrder.isPresent());
        assertEquals(new BigDecimal("20.00"), foundOrder.get().getTotalPrice());
        assertEquals(1, foundOrder.get().getItems().size());
    }
    
    @Test
    void testFindByCreatedAtAfter() {
        // Given
        LocalDateTime cutoffTime = LocalDateTime.now().minusHours(1);
        
        Order oldOrder = new Order(new BigDecimal("10.00"), new ArrayList<>());
        oldOrder.setCreatedAt(LocalDateTime.now().minusHours(2));
        
        Order newOrder = new Order(new BigDecimal("20.00"), new ArrayList<>());
        newOrder.setCreatedAt(LocalDateTime.now());
        
        entityManager.persist(oldOrder);
        entityManager.persist(newOrder);
        entityManager.flush();
        
        // When
        List<Order> recentOrders = orderRepository.findByCreatedAtAfter(cutoffTime);
        
        // Then
        assertEquals(1, recentOrders.size());
        assertEquals(newOrder.getId(), recentOrders.get(0).getId());
    }
    
    @Test
    void testFindByTotalPriceBetween() {
        // Given
        Order cheapOrder = new Order(new BigDecimal("5.00"), new ArrayList<>());
        Order midOrder = new Order(new BigDecimal("15.00"), new ArrayList<>());
        Order expensiveOrder = new Order(new BigDecimal("25.00"), new ArrayList<>());
        
        entityManager.persist(cheapOrder);
        entityManager.persist(midOrder);
        entityManager.persist(expensiveOrder);
        entityManager.flush();
        
        // When
        List<Order> ordersInRange = orderRepository.findByTotalPriceBetween(
            new BigDecimal("10.00"), 
            new BigDecimal("20.00")
        );
        
        // Then
        assertEquals(1, ordersInRange.size());
        assertEquals(midOrder.getId(), ordersInRange.get(0).getId());
    }
    
    @Test
    void testFindByIdempotencyKey() {
        // Given
        Order order = new Order(new BigDecimal("30.00"), new ArrayList<>());
        entityManager.persist(order);
        
        IdempotencyKey key = new IdempotencyKey("test-key-123", order.getId());
        entityManager.persist(key);
        entityManager.flush();
        
        // When
        Optional<Order> foundOrder = orderRepository.findByIdempotencyKey("test-key-123");
        
        // Then
        assertTrue(foundOrder.isPresent());
        assertEquals(order.getId(), foundOrder.get().getId());
        assertEquals(new BigDecimal("30.00"), foundOrder.get().getTotalPrice());
    }
    
    @Test
    void testFindByIdempotencyKeyNotFound() {
        // When
        Optional<Order> foundOrder = orderRepository.findByIdempotencyKey("non-existent-key");
        
        // Then
        assertFalse(foundOrder.isPresent());
    }
    
    @Test
    void testOrderWithItems() {
        // Given
        List<OrderItem> items = new ArrayList<>();
        items.add(new OrderItem(UUID.randomUUID(), "Product A", 1, new BigDecimal("10.00"), new BigDecimal("10.00")));
        items.add(new OrderItem(UUID.randomUUID(), "Product B", 2, new BigDecimal("15.00"), new BigDecimal("30.00")));
        
        Order order = new Order(new BigDecimal("40.00"), items);
        
        // When
        Order savedOrder = orderRepository.save(order);
        entityManager.flush();
        entityManager.clear();
        
        // Then
        Optional<Order> foundOrder = orderRepository.findById(savedOrder.getId());
        assertTrue(foundOrder.isPresent());
        assertEquals(2, foundOrder.get().getItems().size());
        
        // Verify items are properly associated
        foundOrder.get().getItems().forEach(item -> {
            assertEquals(foundOrder.get().getId(), item.getOrder().getId());
        });
    }
}