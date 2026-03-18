package com.aptota.orderservice.client;


import com.aptota.orderservice.dto.request.StockUpdateRequest;
import com.aptota.orderservice.dto.response.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "product-service", fallback = ProductServiceClientFallback.class)
public interface ProductServiceClient {

    @GetMapping("/product-service/api/v1/products/{id}")
    ProductResponse getProductById(@PathVariable Long id);

    @PutMapping("/product-service/api/v1/products/batch/reduce-stock")
    void reduceStockBatch(@RequestBody List<StockUpdateRequest> requests);
}