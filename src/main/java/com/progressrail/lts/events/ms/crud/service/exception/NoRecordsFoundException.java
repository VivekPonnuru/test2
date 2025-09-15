package com.progressrail.lts.events.ms.crud.service.exception;

public class NoRecordsFoundException extends RuntimeException {
    public NoRecordsFoundException(String message) {
        super(message);
    }

    public NoRecordsFoundException(String message, Throwable throwable) {
        super(message, throwable);
    }
}