package com.promoquoter.repository;

import com.promoquoter.entity.Product;
import com.promoquoter.entity.ProductCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for ProductRepository using @DataJpaTest.
 */
@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    private Product electronicsProduct;
    private Product clothingProduct;
    private Product outOfStockProduct;

    @BeforeEach
    void setUp() {
        // Create test products
        electronicsProduct = new Product("Laptop", ProductCategory.ELECTRONICS, new BigDecimal("999.99"), 10);
        clothingProduct = new Product("T-Shirt", ProductCategory.CLOTHING, new BigDecimal("29.99"), 5);
        outOfStockProduct = new Product("Out of Stock Item", ProductCategory.ELECTRONICS, new BigDecimal("199.99"), 0);

        // Persist test data
        entityManager.persistAndFlush(electronicsProduct);
        entityManager.persistAndFlush(clothingProduct);
        entityManager.persistAndFlush(outOfStockProduct);
    }

    @Test
    void testSaveProduct() {
        // Given
        Product newProduct = new Product("New Product", ProductCategory.BOOKS, new BigDecimal("19.99"), 15);

        // When
        Product savedProduct = productRepository.save(newProduct);

        // Then
        assertThat(savedProduct.getId()).isNotNull();
        assertThat(savedProduct.getName()).isEqualTo("New Product");
        assertThat(savedProduct.getCategory()).isEqualTo(ProductCategory.BOOKS);
        assertThat(savedProduct.getPrice()).isEqualByComparingTo(new BigDecimal("19.99"));
        assertThat(savedProduct.getStock()).isEqualTo(15);
        assertThat(savedProduct.getVersion()).isNotNull();
    }

    @Test
    void testFindById() {
        // When
        Optional<Product> foundProduct = productRepository.findById(electronicsProduct.getId());

        // Then
        assertThat(foundProduct).isPresent();
        assertThat(foundProduct.get().getName()).isEqualTo("Laptop");
        assertThat(foundProduct.get().getCategory()).isEqualTo(ProductCategory.ELECTRONICS);
    }

    @Test
    void testFindByIdNotFound() {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When
        Optional<Product> foundProduct = productRepository.findById(nonExistentId);

        // Then
        assertThat(foundProduct).isEmpty();
    }

    @Test
    void testFindAll() {
        // When
        List<Product> allProducts = productRepository.findAll();

        // Then
        assertThat(allProducts).hasSize(3);
        assertThat(allProducts).extracting(Product::getName)
                .containsExactlyInAnyOrder("Laptop", "T-Shirt", "Out of Stock Item");
    }

    @Test
    void testUpdateProduct() {
        // Given
        Product productToUpdate = electronicsProduct;
        Long originalVersion = productToUpdate.getVersion();
        productToUpdate.setPrice(new BigDecimal("899.99"));
        productToUpdate.setStock(8);

        // When
        Product updatedProduct = productRepository.saveAndFlush(productToUpdate);
        entityManager.refresh(updatedProduct);

        // Then
        assertThat(updatedProduct.getPrice()).isEqualByComparingTo(new BigDecimal("899.99"));
        assertThat(updatedProduct.getStock()).isEqualTo(8);
        assertThat(updatedProduct.getVersion()).isGreaterThan(originalVersion);
    }

    @Test
    void testDeleteProduct() {
        // Given
        UUID productId = clothingProduct.getId();

        // When
        productRepository.deleteById(productId);

        // Then
        Optional<Product> deletedProduct = productRepository.findById(productId);
        assertThat(deletedProduct).isEmpty();
        assertThat(productRepository.findAll()).hasSize(2);
    }

    @Test
    void testFindByCategory() {
        // When
        List<Product> electronicsProducts = productRepository.findByCategory(ProductCategory.ELECTRONICS);

        // Then
        assertThat(electronicsProducts).hasSize(2);
        assertThat(electronicsProducts).extracting(Product::getName)
                .containsExactlyInAnyOrder("Laptop", "Out of Stock Item");
    }

    @Test
    void testFindByCategoryOrderByName() {
        // When
        List<Product> electronicsProducts = productRepository.findByCategoryOrderByName(ProductCategory.ELECTRONICS);

        // Then
        assertThat(electronicsProducts).hasSize(2);
        assertThat(electronicsProducts).extracting(Product::getName)
                .containsExactly("Laptop", "Out of Stock Item"); // Alphabetical order
    }

    @Test
    void testFindByCategoryNoResults() {
        // When
        List<Product> booksProducts = productRepository.findByCategory(ProductCategory.BOOKS);

        // Then
        assertThat(booksProducts).isEmpty();
    }

    @Test
    void testFindProductsWithStockGreaterThan() {
        // When
        List<Product> productsWithStock = productRepository.findProductsWithStockGreaterThan(5);

        // Then
        assertThat(productsWithStock).hasSize(1);
        assertThat(productsWithStock.get(0).getName()).isEqualTo("Laptop");
        assertThat(productsWithStock.get(0).getStock()).isEqualTo(10);
    }

    @Test
    void testFindProductsWithStockGreaterThanZero() {
        // When
        List<Product> productsWithStock = productRepository.findProductsWithStockGreaterThan(0);

        // Then
        assertThat(productsWithStock).hasSize(2);
        assertThat(productsWithStock).extracting(Product::getName)
                .containsExactlyInAnyOrder("Laptop", "T-Shirt");
    }

    @Test
    void testFindAvailableProductsByCategory() {
        // When
        List<Product> availableElectronics = productRepository.findAvailableProductsByCategory(ProductCategory.ELECTRONICS);

        // Then
        assertThat(availableElectronics).hasSize(1);
        assertThat(availableElectronics.get(0).getName()).isEqualTo("Laptop");
        assertThat(availableElectronics.get(0).getStock()).isGreaterThan(0);
    }

    @Test
    void testFindAvailableProductsByCategoryNoStock() {
        // Given - create a category with only out-of-stock items
        Product outOfStockClothing = new Product("Out of Stock Shirt", ProductCategory.CLOTHING, new BigDecimal("25.99"), 0);
        entityManager.persistAndFlush(outOfStockClothing);

        // When
        List<Product> availableClothing = productRepository.findAvailableProductsByCategory(ProductCategory.CLOTHING);

        // Then
        assertThat(availableClothing).hasSize(1); // Only the T-Shirt with stock 5
        assertThat(availableClothing.get(0).getName()).isEqualTo("T-Shirt");
    }

    @Test
    void testOptimisticLockingVersion() {
        // Given
        Product product = electronicsProduct;
        Long originalVersion = product.getVersion();

        // When
        product.setStock(product.getStock() - 1);
        Product updatedProduct = productRepository.saveAndFlush(product);
        entityManager.refresh(updatedProduct);

        // Then
        assertThat(updatedProduct.getVersion()).isGreaterThan(originalVersion);
    }
}