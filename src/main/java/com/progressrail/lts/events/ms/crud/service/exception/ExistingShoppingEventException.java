package com.progressrail.lts.events.ms.crud.service.exception;

public class ExistingShoppingEventException extends RuntimeException {

    public ExistingShoppingEventException(String message) {
        super(message);
    }

    public ExistingShoppingEventException(String message, Throwable throwable) {
        super(message, throwable);
    }

}
