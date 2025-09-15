package com.progressrail.lts.events.ms.crud.service.exception;

public class PredictionReasonException extends RuntimeException {

    public PredictionReasonException(String message) {
        super(message);
    }

    public PredictionReasonException(String message, Throwable throwable) {
        super(message, throwable);
    }

}
