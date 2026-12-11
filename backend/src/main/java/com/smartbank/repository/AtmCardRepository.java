package com.smartbank.repository;

import com.smartbank.entity.AtmCard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AtmCardRepository extends JpaRepository<AtmCard, Long> {
    Optional<AtmCard> findByAccountId(Long accountId);
    Optional<AtmCard> findByCardNumber(String cardNumber);
    boolean existsByCardNumber(String cardNumber);
}
