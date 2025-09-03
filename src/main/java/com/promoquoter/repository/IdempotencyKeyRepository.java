package com.promoquoter.repository;

import com.promoquoter.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {
    
    /**
     * Find idempotency key by key value
     */
    Optional<IdempotencyKey> findByKeyValue(String keyValue);
    
    /**
     * Check if idempotency key exists and is not expired
     */
    @Query("SELECT ik FROM IdempotencyKey ik WHERE ik.keyValue = :keyValue AND ik.expiresAt > :currentTime")
    Optional<IdempotencyKey> findValidByKeyValue(@Param("keyValue") String keyValue, 
                                                @Param("currentTime") LocalDateTime currentTime);
    
    /**
     * Delete expired idempotency keys
     */
    @Modifying
    @Query("DELETE FROM IdempotencyKey ik WHERE ik.expiresAt < :currentTime")
    int deleteExpiredKeys(@Param("currentTime") LocalDateTime currentTime);
    
    /**
     * Check if key exists for a different order
     */
    @Query("SELECT COUNT(ik) > 0 FROM IdempotencyKey ik WHERE ik.keyValue = :keyValue AND ik.orderId != :orderId")
    boolean existsByKeyValueAndOrderIdNot(@Param("keyValue") String keyValue, @Param("orderId") UUID orderId);
}