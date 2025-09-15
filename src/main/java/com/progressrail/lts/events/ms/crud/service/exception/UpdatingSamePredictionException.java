package com.progressrail.lts.events.ms.crud.service.exception;

public class UpdatingSamePredictionException extends RuntimeException {

    public UpdatingSamePredictionException(String message) {
        super(message);
    }

    public UpdatingSamePredictionException(String message, Throwable throwable) {
        super(message, throwable);
    }

}
