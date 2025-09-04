package com.promoquoter.repository;

import com.promoquoter.entity.Promotion;
import com.promoquoter.entity.PromotionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for Promotion entity operations
 */
@Repository
public interface PromotionRepository extends JpaRepository<Promotion, UUID> {

    /**
     * Find all active promotions ordered by priority (lower number = higher priority)
     */
    @Query("SELECT p FROM Promotion p WHERE p.active = true ORDER BY p.priority ASC")
    List<Promotion> findActivePromotionsByPriority();

    /**
     * Find active promotions by type ordered by priority (lower number = higher priority)
     */
    @Query("SELECT p FROM Promotion p WHERE p.active = true AND p.type = :type ORDER BY p.priority ASC")
    List<Promotion> findActivePromotionsByTypeOrderByPriority(PromotionType type);

    /**
     * Find all active promotions
     */
    List<Promotion> findByActiveTrue();
}