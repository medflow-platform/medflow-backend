package com.medflow.hospitalservice.exception;

public class ExternalServiceException extends RuntimeException {

    // when an external service call fails

    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}