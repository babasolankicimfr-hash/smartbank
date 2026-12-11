package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class PinLockedException extends SmartBankException {
    public PinLockedException(String message) {
        super(HttpStatus.LOCKED, "PIN_LOCKED", message);
    }
}
