package com.aptota.productservice.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String sku) {
        super(sku);
    }
}