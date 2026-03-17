package com.aptota.orderservice.client;

import com.aptota.orderservice.dto.response.ProductResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ProductServiceClientFallback implements ProductServiceClient {

    @Override
    public ProductResponse getProductById(Long id) {
        log.error("Fallback: product-service is unavailable for product id: {}", id);
        return null;
    }

    @Override
    public void reduceStock(Long id, int quantity) {
        log.error("Fallback: product-service is unavailable. Could not reduce stock for product id: {}", id);
    }
}