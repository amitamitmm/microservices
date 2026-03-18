package com.aptota.productservice.service;

import com.aptota.productservice.dto.ProductRequest;
import com.aptota.productservice.dto.ProductResponse;
import com.aptota.productservice.dto.StockUpdateRequest;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {

    ProductResponse createProduct(ProductRequest request);
    ProductResponse getProductById(Long id);
    ProductResponse getProductBySku(String sku);
    List<ProductResponse> getAllProducts();
    List<ProductResponse> searchProductsByName(String name);
    List<ProductResponse> getProductsByPriceRange(BigDecimal minPrice, BigDecimal maxPrice);
    List<ProductResponse> getInStockProducts();
    List<ProductResponse> getLowStockProducts(int threshold);
    List<ProductResponse> searchByKeyword(String keyword);
    ProductResponse updateProduct(Long id, ProductRequest request);
    void deleteProduct(Long id);
    // ProductService interface
    void reduceStockBatch(List<StockUpdateRequest> requests);
}