package com.aptota.productservice.controller;

import com.aptota.productservice.dto.ProductRequest;
import com.aptota.productservice.dto.ProductResponse;
import com.aptota.productservice.dto.StockUpdateRequest;
import com.aptota.productservice.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Slf4j
@Validated
public class ProductController {

    private final ProductService productService;

    // ─── CREATE ───────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request) {
        log.info("REST request to create product with SKU: {}", request.getSku());
        ProductResponse response = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ─── READ ─────────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable Long id) {
        log.info("REST request to get product by id: {}", id);
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/sku/{sku}")
    public ResponseEntity<ProductResponse> getProductBySku(
            @PathVariable String sku) {
        log.info("REST request to get product by SKU: {}", sku);
        return ResponseEntity.ok(productService.getProductBySku(sku));
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        log.info("REST request to get all products");
        return ResponseEntity.ok(productService.getAllProducts());
    }

    // ─── SEARCH ───────────────────────────────────────────────────────────────

    @GetMapping("/search")
    public ResponseEntity<List<ProductResponse>> searchProductsByName(
            @RequestParam String name) {
        log.info("REST request to search products by name: {}", name);
        return ResponseEntity.ok(productService.searchProductsByName(name));
    }

    @GetMapping("/search/keyword")
    public ResponseEntity<List<ProductResponse>> searchByKeyword(
            @RequestParam String keyword) {
        log.info("REST request to search products by keyword: {}", keyword);
        return ResponseEntity.ok(productService.searchByKeyword(keyword));
    }

    @GetMapping("/price-range")
    public ResponseEntity<List<ProductResponse>> getProductsByPriceRange(
            @RequestParam BigDecimal minPrice,
            @RequestParam BigDecimal maxPrice) {
        log.info("REST request to get products between price {} and {}", minPrice, maxPrice);
        return ResponseEntity.ok(productService.getProductsByPriceRange(minPrice, maxPrice));
    }

    // ─── STOCK ────────────────────────────────────────────────────────────────

    @GetMapping("/in-stock")
    public ResponseEntity<List<ProductResponse>> getInStockProducts() {
        log.info("REST request to get in-stock products");
        return ResponseEntity.ok(productService.getInStockProducts());
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<ProductResponse>> getLowStockProducts(
            @RequestParam(defaultValue = "5") @Min(1) int threshold) {
        log.info("REST request to get low stock products with threshold: {}", threshold);
        return ResponseEntity.ok(productService.getLowStockProducts(threshold));
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        log.info("REST request to update product with id: {}", id);
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id) {
        log.info("REST request to delete product with id: {}", id);
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    // ✅ Single batch endpoint to reduce stock for multiple products
    @PutMapping("/batch/reduce-stock")
    public ResponseEntity<Void> reduceStockBatch(
            @RequestBody @Valid List<StockUpdateRequest> requests) {
        log.info("REST request to reduce stock in batch | products count: {}",
                requests.size());
        productService.reduceStockBatch(requests);
        log.info("Batch stock reduction completed | products count: {}",
                requests.size());
        return ResponseEntity.noContent().build();
    }
}