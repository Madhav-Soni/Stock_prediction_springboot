package com.stockflow.prediction.exception;

import org.springframework.http.HttpStatus;

public class InventoryServiceException extends RuntimeException {
    private final HttpStatus status;

    public InventoryServiceException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
