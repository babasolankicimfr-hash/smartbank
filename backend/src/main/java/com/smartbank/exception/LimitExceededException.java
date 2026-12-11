package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class LimitExceededException extends SmartBankException {
    public LimitExceededException(String message) {
        super(HttpStatus.BAD_REQUEST, "LIMIT_EXCEEDED", message);
    }
}
