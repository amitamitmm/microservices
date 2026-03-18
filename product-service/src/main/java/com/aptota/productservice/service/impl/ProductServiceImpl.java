package com.aptota.productservice.service.impl;

import com.aptota.productservice.dto.ProductRequest;
import com.aptota.productservice.dto.ProductResponse;
import com.aptota.productservice.dto.StockUpdateRequest;
import com.aptota.productservice.entity.Product;
import com.aptota.productservice.exception.DuplicateSkuException;
import com.aptota.productservice.exception.InsufficientStockException;
import com.aptota.productservice.exception.ProductNotFoundException;
import com.aptota.productservice.repository.ProductRepository;
import com.aptota.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    public ProductResponse createProduct(ProductRequest request) {
        log.info("Creating product with SKU: {}", request.getSku());

        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateSkuException(request.getSku());
        }

        Product product = mapToEntity(request);
        Product savedProduct = productRepository.save(product);

        log.info("Product created successfully with id: {}", savedProduct.getId());
        return mapToResponse(savedProduct);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        log.info("Fetching product with id: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return mapToResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductBySku(String sku) {
        log.info("Fetching product with SKU: {}", sku);
        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with SKU: " + sku));
        return mapToResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        log.info("Fetching all products");
        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> searchProductsByName(String name) {
        log.info("Searching products by name: {}", name);
        return productRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        log.info("Fetching products between price {} and {}", minPrice, maxPrice);
        return productRepository.findByPriceRangeOrdered(minPrice, maxPrice)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getInStockProducts() {
        log.info("Fetching in-stock products");
        return productRepository.findByQuantityGreaterThan(0)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts(int threshold) {
        log.info("Fetching low stock products with threshold: {}", threshold);
        return productRepository.findLowStockProducts(threshold)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> searchByKeyword(String keyword) {
        log.info("Searching products by keyword: {}", keyword);
        return productRepository.searchByKeyword(keyword)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        log.info("Updating product with id: {}", id);

        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        // Check SKU conflict only if SKU is being changed
        if (!existingProduct.getSku().equals(request.getSku())
                && productRepository.existsBySku(request.getSku())) {
            throw new DuplicateSkuException(request.getSku());
        }

        existingProduct.setName(request.getName());
        existingProduct.setDescription(request.getDescription());
        existingProduct.setPrice(request.getPrice());
        existingProduct.setQuantity(request.getQuantity());
        existingProduct.setSku(request.getSku());

        Product updatedProduct = productRepository.save(existingProduct);
        log.info("Product updated successfully with id: {}", updatedProduct.getId());
        return mapToResponse(updatedProduct);
    }

    @Override
    public void deleteProduct(Long id) {
        log.info("Deleting product with id: {}", id);

        if (!productRepository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }

        productRepository.deleteById(id);
        log.info("Product deleted successfully with id: {}", id);
    }

    // ─── Mapper Methods ───────────────────────────────────────────────────────

    private Product mapToEntity(ProductRequest request) {
        return Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .quantity(request.getQuantity())
                .sku(request.getSku())
                .build();
    }

    private ProductResponse mapToResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .quantity(product.getQuantity())
                .sku(product.getSku())
                .inStock(product.getQuantity() > 0)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    // ProductServiceImpl
    @Override
    @Transactional
    public void reduceStockBatch(List<StockUpdateRequest> requests) {
        log.info("Processing batch stock reduction | count: {}",
                requests.size());

        // ✅ Fetch all products in ONE query
        List<Long> productIds = requests.stream()
                .map(StockUpdateRequest::getProductId)
                .toList();

        List<Product> products = productRepository
                .findAllById(productIds);

        if (products.size() != requests.size()) {
            List<Long> foundIds = products.stream()
                    .map(Product::getId)
                    .toList();
            List<Long> missingIds = productIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .toList();
            throw new ProductNotFoundException(
                    "Products not found with ids: " + missingIds);
        }

        // ✅ Build map for quick lookup
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId,
                        product -> product));

        // ✅ Update all products in memory
        requests.forEach(request -> {
            Product product = productMap.get(request.getProductId());

            if (product.getQuantity() < request.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: "
                                + product.getName()
                                + " | Available: " + product.getQuantity()
                                + " | Requested: " + request.getQuantity());
            }

            product.setQuantity(
                    product.getQuantity() - request.getQuantity());

            log.debug("Stock reduced | productId: {} | name: {} | "
                            + "previous: {} | reduced by: {} | remaining: {}",
                    product.getId(),
                    product.getName(),
                    product.getQuantity() + request.getQuantity(),
                    request.getQuantity(),
                    product.getQuantity());
        });

        // ✅ Save all products in ONE batch query
        productRepository.saveAll(products);

        log.info("Batch stock reduction completed successfully | count: {}",
                requests.size());
    }
}