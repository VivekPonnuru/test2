package com.progressrail.lts.events.ms.crud.service.exception;

public class ServiceNotReachableException extends RuntimeException {

    public ServiceNotReachableException(String message) {
        super(message);
    }

    public ServiceNotReachableException(String message, Throwable throwable) {
        super(message, throwable);
    }
}
