package com.aptota.orderservice.client;

import com.aptota.orderservice.dto.request.StockUpdateRequest;
import com.aptota.orderservice.dto.response.ProductResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class ProductServiceClientFallback implements ProductServiceClient {

    @Override
    public ProductResponse getProductById(Long id) {
        log.error("Fallback: product-service is unavailable for product id: {}", id);
        return null;
    }

    @Override
    public void reduceStockBatch(List<StockUpdateRequest> requests) {
        log.error("Fallback | product-service unavailable | "
                        + "batch stock reduction failed | count: {}",
                requests.size());
    }
}