package com.smartbank.service;

import com.smartbank.dto.atm.CardStatusDto;
import com.smartbank.dto.atm.ChangePinRequest;
import com.smartbank.dto.atm.SetPinRequest;
import com.smartbank.entity.AtmCard;

public interface PinService {
    CardStatusDto getCardStatus(Long userId);
    void setInitialPin(Long userId, SetPinRequest request);
    void changePin(Long userId, ChangePinRequest request);
    void verifyPin(AtmCard card, String rawPin);
    void recordFailedPinAttempt(Long cardId);
    void resetPinAttempts(Long cardId);
}
