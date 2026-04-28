package com.medflow.hospitalservice.exception;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        //400 Bad Request
        super(message);
    }
}
