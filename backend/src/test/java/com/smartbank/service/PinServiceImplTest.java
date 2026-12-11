package com.smartbank.service;

import com.smartbank.dto.atm.SetPinRequest;
import com.smartbank.entity.AtmCard;
import com.smartbank.entity.BankAccount;
import com.smartbank.entity.Customer;
import com.smartbank.entity.User;
import com.smartbank.enums.CardStatus;
import com.smartbank.enums.Role;
import com.smartbank.exception.InvalidPinException;
import com.smartbank.exception.PinLockedException;
import com.smartbank.repository.AtmCardRepository;
import com.smartbank.repository.BankAccountRepository;
import com.smartbank.repository.CustomerRepository;
import com.smartbank.repository.UserRepository;
import com.smartbank.service.impl.PinAttemptTracker;
import com.smartbank.service.impl.PinServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PinServiceImplTest {

    @Mock private AtmCardRepository atmCardRepository;
    @Mock private BankAccountRepository bankAccountRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private UserRepository userRepository;
    @Mock private PinAttemptTracker pinAttemptTracker;
    @Mock private NotificationService notificationService;
    @Mock private AuditLogService auditLogService;

    private PasswordEncoder passwordEncoder;
    private PinServiceImpl pinService;

    private User user;
    private Customer customer;
    private BankAccount account;
    private AtmCard card;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        pinService = new PinServiceImpl(
                atmCardRepository, bankAccountRepository, customerRepository,
                userRepository, passwordEncoder, pinAttemptTracker,
                notificationService, auditLogService
        );

        user = new User();
        user.setId(1L);
        user.setUsername("SB100001");
        user.setPasswordHash(passwordEncoder.encode("Secret@123"));
        user.setRole(Role.CUSTOMER);

        customer = new Customer();
        customer.setId(10L);
        customer.setUser(user);

        account = new BankAccount();
        account.setId(20L);
        account.setCustomer(customer);

        card = new AtmCard();
        card.setId(30L);
        card.setAccount(account);
        card.setCardHolderName("AARAV SHARMA");
        card.setCardStatus(CardStatus.ACTIVE);
    }

    @Test
    void setInitialPin_shouldEncodeAndSavePin() {
        card.setPinSet(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(customerRepository.findByUserId(1L)).thenReturn(Optional.of(customer));
        when(bankAccountRepository.findFirstByCustomerIdOrderByIdAsc(10L)).thenReturn(Optional.of(account));
        when(atmCardRepository.findByAccountId(20L)).thenReturn(Optional.of(card));

        pinService.setInitialPin(1L, new SetPinRequest("Secret@123", "4567"));

        assertTrue(card.isPinSet());
        assertTrue(passwordEncoder.matches("4567", card.getPinHash()));
        verify(atmCardRepository).save(card);
    }

    @Test
    void verifyPin_shouldThrowInvalidPin_whenWrongPinProvided() {
        card.setPinSet(true);
        card.setPinHash(passwordEncoder.encode("1234"));
        when(pinAttemptTracker.recordFailedAttempt(30L)).thenReturn(2);

        assertThrows(InvalidPinException.class, () -> pinService.verifyPin(card, "9999"));
        verify(pinAttemptTracker).recordFailedAttempt(30L);
    }

    @Test
    void verifyPin_shouldThrowPinLocked_whenAttemptsExhausted() {
        card.setPinSet(true);
        card.setPinHash(passwordEncoder.encode("1234"));
        when(pinAttemptTracker.recordFailedAttempt(30L)).thenReturn(0);

        assertThrows(PinLockedException.class, () -> pinService.verifyPin(card, "9999"));
    }
}
