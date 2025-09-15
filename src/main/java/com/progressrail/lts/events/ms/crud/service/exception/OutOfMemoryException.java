package com.progressrail.lts.events.ms.crud.service.exception;

public class OutOfMemoryException extends RuntimeException {
    public OutOfMemoryException(String message) {
        super(message);
    }

    public OutOfMemoryException(String message, Throwable throwable) {
        super(message, throwable);
    }
}