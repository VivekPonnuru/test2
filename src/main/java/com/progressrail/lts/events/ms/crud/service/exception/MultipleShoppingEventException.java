package com.progressrail.lts.events.ms.crud.service.exception;

public class MultipleShoppingEventException extends RuntimeException {

    public MultipleShoppingEventException(String message) {
        super(message);
    }

    public MultipleShoppingEventException(String message, Throwable throwable) {
        super(message, throwable);
    }

}
