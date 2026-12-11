package com.smartbank.service.impl;

import com.smartbank.entity.AtmCard;
import com.smartbank.enums.CardStatus;
import com.smartbank.repository.AtmCardRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PinAttemptTracker {

    private final AtmCardRepository atmCardRepository;
    private final int maxPinAttempts;
    private final int pinLockMinutes;

    public PinAttemptTracker(
            AtmCardRepository atmCardRepository,
            @Value("${smartbank.security.max-pin-attempts:3}") int maxPinAttempts,
            @Value("${smartbank.security.pin-lock-minutes:15}") int pinLockMinutes) {
        this.atmCardRepository = atmCardRepository;
        this.maxPinAttempts = maxPinAttempts;
        this.pinLockMinutes = pinLockMinutes;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recordFailedAttempt(Long cardId) {
        AtmCard card = atmCardRepository.findById(cardId).orElse(null);
        if (card == null) {
            return 0;
        }
        int attempts = card.getFailedPinAttempts() + 1;
        card.setFailedPinAttempts(attempts);
        if (attempts >= maxPinAttempts) {
            card.setPinLockedUntil(LocalDateTime.now().plusMinutes(pinLockMinutes));
            card.setCardStatus(CardStatus.BLOCKED);
        }
        atmCardRepository.save(card);
        return Math.max(0, maxPinAttempts - attempts);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void resetAttempts(Long cardId) {
        AtmCard card = atmCardRepository.findById(cardId).orElse(null);
        if (card == null) {
            return;
        }
        if (card.getFailedPinAttempts() > 0 || card.getPinLockedUntil() != null) {
            card.setFailedPinAttempts(0);
            card.setPinLockedUntil(null);
            if (card.getCardStatus() == CardStatus.BLOCKED) {
                card.setCardStatus(CardStatus.ACTIVE);
            }
            atmCardRepository.save(card);
        }
    }
}
