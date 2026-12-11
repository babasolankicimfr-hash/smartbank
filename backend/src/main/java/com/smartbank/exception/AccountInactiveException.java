package com.smartbank.exception;

import org.springframework.http.HttpStatus;

public class AccountInactiveException extends SmartBankException {
    public AccountInactiveException(String message) {
        super(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", message);
    }
}
