package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class InvalidPinException extends SmartBankException {
    public InvalidPinException(String message) {
        super(HttpStatus.UNAUTHORIZED, "INVALID_PIN", message);
    }
}
