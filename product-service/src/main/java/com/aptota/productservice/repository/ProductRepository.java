package com.aptota.productservice.repository;

import com.aptota.productservice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Find by SKU
    Optional<Product> findBySku(String sku);

    // Find by name (case-insensitive)
    List<Product> findByNameContainingIgnoreCase(String name);

    // Find by price range
    List<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    // Find products with quantity greater than zero (in stock)
    List<Product> findByQuantityGreaterThan(int quantity);

    // Check if SKU already exists
    boolean existsBySku(String sku);

    // Find by name and price less than
    List<Product> findByNameContainingIgnoreCaseAndPriceLessThanEqual(String name, BigDecimal maxPrice);

    // Custom JPQL - find low stock products
    @Query("SELECT p FROM Product p WHERE p.quantity <= :threshold")
    List<Product> findLowStockProducts(@Param("threshold") int threshold);

    // Custom JPQL - find products by price range ordered by price ASC
    @Query("SELECT p FROM Product p WHERE p.price BETWEEN :minPrice AND :maxPrice ORDER BY p.price ASC")
    List<Product> findByPriceRangeOrdered(@Param("minPrice") BigDecimal minPrice,
                                           @Param("maxPrice") BigDecimal maxPrice);

    // Native query - search by name or description
    @Query(value = "SELECT * FROM products WHERE name ILIKE %:keyword% OR description ILIKE %:keyword%",
           nativeQuery = true)
    List<Product> searchByKeyword(@Param("keyword") String keyword);
}