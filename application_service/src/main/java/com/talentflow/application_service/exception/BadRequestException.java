package com.talentflow.application_service.exception;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
