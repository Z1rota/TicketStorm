package org.zirota.orderservice.exception;

public class TicketPoolNotFoundException extends RuntimeException {
    public TicketPoolNotFoundException(String message) {
        super(message);
    }
}
