package com.smartbank.util;

import java.security.SecureRandom;

public final class BankingUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    private BankingUtils() {}

    public static String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "XXXX";
        }
        String tail = accountNumber.substring(accountNumber.length() - 4);
        return "XXXX XXXX " + tail;
    }

    public static String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() <= 4) {
            return "XXXX";
        }
        String tail = cardNumber.substring(cardNumber.length() - 4);
        return "XXXX XXXX XXXX " + tail;
    }

    public static String generateDigits(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    public static String generateTransactionRef() {
        return "SB" + System.currentTimeMillis() + generateDigits(4);
    }
}
