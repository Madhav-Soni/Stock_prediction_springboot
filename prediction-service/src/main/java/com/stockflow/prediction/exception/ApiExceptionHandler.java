package com.stockflow.prediction.exception;

import com.stockflow.prediction.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(InventoryServiceException.class)
    public ResponseEntity<ApiError> handleInventory(InventoryServiceException exception) {
        return error(exception.getStatus(), exception.getStatus().name(), exception.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> handleBadRequest(BadRequestException exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", "Invalid value for parameter '" + exception.getName() + "'.");
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        ApiError body = new ApiError(Instant.now(), status.value(), code, message);
        return ResponseEntity.status(status).body(body);
    }
}
