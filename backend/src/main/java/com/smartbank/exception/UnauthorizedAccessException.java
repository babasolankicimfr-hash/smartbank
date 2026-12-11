package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedAccessException extends SmartBankException {
    public UnauthorizedAccessException(String message) {
        super(HttpStatus.FORBIDDEN, "ACCESS_DENIED", message);
    }
}
