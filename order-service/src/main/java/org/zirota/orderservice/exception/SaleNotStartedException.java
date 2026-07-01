package org.zirota.orderservice.exception;

public class SaleNotStartedException extends RuntimeException {
    public SaleNotStartedException(String message) {
        super(message);
    }
}
