package com.smartbank.service;

import com.smartbank.dto.account.AccountSummaryDto;
import com.smartbank.dto.atm.AtmAuthRequest;
import com.smartbank.dto.atm.AtmAuthResponse;
import com.smartbank.dto.atm.ChangePinRequest;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.dto.transaction.WithdrawRequest;

import java.util.List;

public interface AtmService {
    AtmAuthResponse authenticateAtm(AtmAuthRequest request);
    AccountSummaryDto getAtmBalance(Long userId);
    TransactionDto atmWithdraw(Long userId, WithdrawRequest request);
    List<TransactionDto> atmMiniStatement(Long userId);
    void atmChangePin(Long userId, ChangePinRequest request);
}
