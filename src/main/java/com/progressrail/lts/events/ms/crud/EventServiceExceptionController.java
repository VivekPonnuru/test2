package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.ms.crud.service.exception.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class EventServiceExceptionController {

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {ResourceNotFoundException.class})
    public String handleResourceNotFoundException(ResourceNotFoundException resourceNotFoundException) {
        return resourceNotFoundException.getMessage();
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(value = {ServiceNotReachableException.class})
    public String handleServiceNotReachableException(ServiceNotReachableException serviceNotReachableException) {
        return serviceNotReachableException.getMessage();
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(value = {ExistingShoppingEventException.class})
    public String handleExistingShoppingEventException(ExistingShoppingEventException existingShoppingEventException) {
        return existingShoppingEventException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {PredictionReasonException.class})
    public String handlePredictionReasonException(PredictionReasonException predictionReasonException) {
        return predictionReasonException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {UpdatingSamePredictionException.class})
    public String handleUpdatingSamePredictionException(UpdatingSamePredictionException updatingSamePredictionException) {
        return updatingSamePredictionException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {NotAPredictionMetaTagCodeException.class})
    public String handleNotAPredictionMetaTagCodeException(NotAPredictionMetaTagCodeException notAPredictionMetaTagCodeException) {
        return notAPredictionMetaTagCodeException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {DropPredictionMetaTagCodeException.class})
    public String handleDropPredictionMetaTagCodeException(DropPredictionMetaTagCodeException dropPredictionMetaTagCodeException) {
        return dropPredictionMetaTagCodeException.getMessage();
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(value = {Exception.class})
    public String handleServiceNotReachableException(Exception exception) {
        return exception.getMessage();
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(value = {DataIntegrityViolationException.class})
    public String handleDataIntegrityViolationException(DataIntegrityViolationException dataIntegrityViolationException) {
        return dataIntegrityViolationException.getLocalizedMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {ValidationException.class})
    public String handleValidationException(ValidationException validationException) {
        return validationException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {MultipleShoppingEventException.class})
    public String handleMultipleShoppingEventException(MultipleShoppingEventException multipleShoppingEventException) {
        return multipleShoppingEventException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(value = {MissingServletRequestParameterException.class})
    public String handleMissingServletRequestParameterException(MissingServletRequestParameterException missingServletRequestParameterException) {
        return missingServletRequestParameterException.getMessage();
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public String handleValidationExceptions(MethodArgumentNotValidException ex) {
        // Extract and concatenate all error messages into a single string
        return ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fieldError -> fieldError.getDefaultMessage())
                .collect(Collectors.joining("; "));
    }
}
