package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends SmartBankException {
    public InsufficientBalanceException(String message) {
        super(HttpStatus.BAD_REQUEST, "INSUFFICIENT_BALANCE", message);
    }
}
