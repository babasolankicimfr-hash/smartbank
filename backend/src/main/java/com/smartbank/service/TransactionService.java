package com.smartbank.service;

import com.smartbank.dto.transaction.*;
import com.smartbank.enums.TransactionChannel;
import com.smartbank.enums.TransactionType;

import java.time.LocalDate;
import java.util.List;

public interface TransactionService {
    TransactionDto deposit(Long userId, DepositRequest request, TransactionChannel channel);
    TransactionDto withdraw(Long userId, WithdrawRequest request, TransactionChannel channel);
    TransactionDto transfer(Long userId, TransferRequest request);
    BeneficiaryVerifyResponse verifyBeneficiaryAccount(Long userId, String accountNumber);
    List<TransactionDto> getMiniStatement(Long userId);
    PageResponse<TransactionDto> getTransactionHistory(
            Long userId, TransactionType type, String txnRef,
            LocalDate startDate, LocalDate endDate, int page, int size);
}
