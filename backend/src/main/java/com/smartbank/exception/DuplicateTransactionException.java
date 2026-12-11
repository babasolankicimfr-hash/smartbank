package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class DuplicateTransactionException extends SmartBankException {
    public DuplicateTransactionException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_TRANSACTION", message);
    }
}
