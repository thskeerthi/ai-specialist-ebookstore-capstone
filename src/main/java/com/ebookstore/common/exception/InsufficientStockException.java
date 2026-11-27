package com.ebookstore.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when order placement is attempted but inventory stock is insufficient.
 * Maps to HTTP 409 Conflict (concurrent stock exhaustion).
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String bookTitle, int requested, int available) {
        super(String.format(
                "Insufficient stock for '%s': requested %d, available %d",
                bookTitle, requested, available));
    }
}
