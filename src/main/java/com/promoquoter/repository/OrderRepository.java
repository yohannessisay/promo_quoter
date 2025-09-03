package com.promoquoter.repository;

import com.promoquoter.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    
    /**
     * Find orders created after a specific date
     */
    List<Order> findByCreatedAtAfter(LocalDateTime date);
    
    /**
     * Find orders by total price range
     */
    @Query("SELECT o FROM Order o WHERE o.totalPrice BETWEEN :minPrice AND :maxPrice")
    List<Order> findByTotalPriceBetween(@Param("minPrice") java.math.BigDecimal minPrice, 
                                       @Param("maxPrice") java.math.BigDecimal maxPrice);
    
    /**
     * Find order by idempotency key
     */
    @Query("SELECT o FROM Order o JOIN IdempotencyKey ik ON o.id = ik.orderId WHERE ik.keyValue = :keyValue")
    Optional<Order> findByIdempotencyKey(@Param("keyValue") String keyValue);
}