package com.promoquoter.repository;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository interface for Product entity providing CRUD operations and custom queries.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    /**
     * Find all products by category.
     *
     * @param category the product category to filter by
     * @return list of products in the specified category
     */
    List<Product> findByCategory(ProductCategory category);

    /**
     * Find all products by category ordered by name.
     *
     * @param category the product category to filter by
     * @return list of products in the specified category ordered by name
     */
    List<Product> findByCategoryOrderByName(ProductCategory category);

    /**
     * Find products with stock greater than specified amount.
     *
     * @param minStock minimum stock level
     * @return list of products with stock above the minimum
     */
    @Query("SELECT p FROM Product p WHERE p.stock > :minStock")
    List<Product> findProductsWithStockGreaterThan(@Param("minStock") Integer minStock);

    /**
     * Find products by category with available stock.
     *
     * @param category the product category to filter by
     * @return list of products in category with stock > 0
     */
    @Query("SELECT p FROM Product p WHERE p.category = :category AND p.stock > 0")
    List<Product> findAvailableProductsByCategory(@Param("category") ProductCategory category);
}