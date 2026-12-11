package com.smartbank.service;

import com.smartbank.dto.transaction.DepositRequest;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.dto.transaction.TransferRequest;
import com.smartbank.dto.transaction.WithdrawRequest;
import com.smartbank.entity.AtmCard;
import com.smartbank.entity.BankAccount;
import com.smartbank.entity.Customer;
import com.smartbank.entity.Transaction;
import com.smartbank.entity.User;
import com.smartbank.enums.*;
import com.smartbank.exception.*;
import com.smartbank.repository.AtmCardRepository;
import com.smartbank.repository.BankAccountRepository;
import com.smartbank.repository.TransactionRepository;
import com.smartbank.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock private BankAccountRepository bankAccountRepository;
    @Mock private AtmCardRepository atmCardRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountService accountService;
    @Mock private PinService pinService;
    @Mock private NotificationService notificationService;
    @Mock private AuditLogService auditLogService;

    private TransactionServiceImpl transactionService;

    private BankAccount senderAccount;
    private BankAccount receiverAccount;
    private AtmCard senderCard;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionServiceImpl(
                bankAccountRepository,
                atmCardRepository,
                transactionRepository,
                accountService,
                pinService,
                notificationService,
                auditLogService,
                new BigDecimal("50000.00")
        );

        User u1 = new User();
        u1.setId(1L);
        u1.setUsername("SB100001");
        u1.setRole(Role.CUSTOMER);

        Customer c1 = new Customer();
        c1.setId(1L);
        c1.setUser(u1);
        c1.setCustomerId("SB100001");
        c1.setFullName("Aarav Sharma");

        senderAccount = new BankAccount();
        senderAccount.setId(10L);
        senderAccount.setCustomer(c1);
        senderAccount.setAccountNumber("401100001001");
        senderAccount.setAccountType(AccountType.SAVINGS);
        senderAccount.setBalance(new BigDecimal("10000.00"));
        senderAccount.setStatus(AccountStatus.ACTIVE);

        senderCard = new AtmCard();
        senderCard.setId(100L);
        senderCard.setAccount(senderAccount);
        senderCard.setPinSet(true);

        User u2 = new User();
        u2.setId(2L);
        u2.setUsername("SB100002");
        u2.setRole(Role.CUSTOMER);

        Customer c2 = new Customer();
        c2.setId(2L);
        c2.setUser(u2);
        c2.setCustomerId("SB100002");
        c2.setFullName("Priya Nair");

        receiverAccount = new BankAccount();
        receiverAccount.setId(20L);
        receiverAccount.setCustomer(c2);
        receiverAccount.setAccountNumber("401100001002");
        receiverAccount.setAccountType(AccountType.CURRENT);
        receiverAccount.setBalance(new BigDecimal("5000.00"));
        receiverAccount.setStatus(AccountStatus.ACTIVE);
    }

    @Test
    void deposit_shouldIncreaseBalanceAndSaveTransaction() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(bankAccountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionDto result = transactionService.deposit(
                1L, new DepositRequest(new BigDecimal("2500.00"), "Salary", "key-dep-1"), TransactionChannel.WEB);

        assertEquals(new BigDecimal("12500.00"), senderAccount.getBalance());
        assertEquals(new BigDecimal("12500.00"), result.balanceAfter());
        assertEquals("DEPOSIT", result.transactionType());
        verify(notificationService).notify(any(), any(), any(), eq(NotificationCategory.TRANSACTION));
    }

    @Test
    void withdraw_shouldThrowInsufficientBalance_whenAmountExceedsBalance() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(bankAccountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(atmCardRepository.findByAccountId(10L)).thenReturn(Optional.of(senderCard));

        WithdrawRequest request = new WithdrawRequest(new BigDecimal("25000.00"), "1234", "ATM", "key-wd-1");
        assertThrows(InsufficientBalanceException.class,
                () -> transactionService.withdraw(1L, request, TransactionChannel.ATM));
        assertEquals(new BigDecimal("10000.00"), senderAccount.getBalance());
    }

    @Test
    void withdraw_shouldThrowLimitExceeded_whenDailyLimitReached() {
        senderAccount.setBalance(new BigDecimal("100000.00"));
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(bankAccountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(atmCardRepository.findByAccountId(10L)).thenReturn(Optional.of(senderCard));
        when(transactionRepository.sumAmountByAccountAndTypeSince(eq(10L), eq(TransactionType.WITHDRAWAL), any()))
                .thenReturn(new BigDecimal("45000.00"));

        WithdrawRequest request = new WithdrawRequest(new BigDecimal("10000.00"), "1234", "ATM", "key-wd-2");
        assertThrows(LimitExceededException.class,
                () -> transactionService.withdraw(1L, request, TransactionChannel.ATM));
    }

    @Test
    void transfer_shouldRejectDuplicateIdempotencyKey() {
        when(transactionRepository.findByIdempotencyKey("dup-key-1")).thenReturn(Optional.of(new Transaction()));
        TransferRequest request = new TransferRequest("401100001002", new BigDecimal("500.00"), "1234", "Rent", "dup-key-1");

        assertThrows(DuplicateTransactionException.class, () -> transactionService.transfer(1L, request));
        verify(bankAccountRepository, never()).save(any());
    }

    @Test
    void transfer_shouldUpdateBothAccountsAtomically() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(bankAccountRepository.findByAccountNumber("401100001002")).thenReturn(Optional.of(receiverAccount));
        when(bankAccountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(bankAccountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(receiverAccount));
        when(atmCardRepository.findByAccountId(10L)).thenReturn(Optional.of(senderCard));
        when(transactionRepository.sumAmountByAccountAndTypeSince(eq(10L), eq(TransactionType.TRANSFER_OUT), any()))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransferRequest request = new TransferRequest("401100001002", new BigDecimal("3000.00"), "1234", "Invoice", "xfer-1");
        TransactionDto result = transactionService.transfer(1L, request);

        assertEquals(new BigDecimal("7000.00"), senderAccount.getBalance());
        assertEquals(new BigDecimal("8000.00"), receiverAccount.getBalance());
        assertEquals("TRANSFER_OUT", result.transactionType());
        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    @Test
    void transfer_shouldRejectSelfTransfer() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        TransferRequest request = new TransferRequest("401100001001", new BigDecimal("500.00"), "1234", "Self", "xfer-self");

        assertThrows(BadRequestException.class, () -> transactionService.transfer(1L, request));
    }
}
