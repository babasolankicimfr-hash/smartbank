package com.smartbank.service.impl;

import com.smartbank.dto.transaction.*;
import com.smartbank.entity.AtmCard;
import com.smartbank.entity.BankAccount;
import com.smartbank.entity.Transaction;
import com.smartbank.entity.User;
import com.smartbank.enums.*;
import com.smartbank.exception.*;
import com.smartbank.repository.AtmCardRepository;
import com.smartbank.repository.BankAccountRepository;
import com.smartbank.repository.TransactionRepository;
import com.smartbank.service.*;
import com.smartbank.util.BankingUtils;
import com.smartbank.util.DtoMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class TransactionServiceImpl implements TransactionService {

    private final BankAccountRepository bankAccountRepository;
    private final AtmCardRepository atmCardRepository;
    private final TransactionRepository transactionRepository;
    private final AccountService accountService;
    private final PinService pinService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final BigDecimal suspiciousThreshold;

    public TransactionServiceImpl(
            BankAccountRepository bankAccountRepository,
            AtmCardRepository atmCardRepository,
            TransactionRepository transactionRepository,
            AccountService accountService,
            PinService pinService,
            NotificationService notificationService,
            AuditLogService auditLogService,
            @Value("${smartbank.security.suspicious-amount-threshold:50000.00}") BigDecimal suspiciousThreshold) {
        this.bankAccountRepository = bankAccountRepository;
        this.atmCardRepository = atmCardRepository;
        this.transactionRepository = transactionRepository;
        this.accountService = accountService;
        this.pinService = pinService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.suspiciousThreshold = suspiciousThreshold;
    }

    @Override
    @Transactional
    public TransactionDto deposit(Long userId, DepositRequest request, TransactionChannel channel) {
        checkIdempotency(request.idempotencyKey());
        BankAccount primary = accountService.getPrimaryAccountByUserId(userId);
        BankAccount lockedAccount = bankAccountRepository.findByIdForUpdate(primary.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        ensureAccountActive(lockedAccount, "Account is not active for deposits");

        BigDecimal amount = validatePositiveAmount(request.amount());
        BigDecimal newBalance = lockedAccount.getBalance().add(amount);
        lockedAccount.setBalance(newBalance);
        bankAccountRepository.save(lockedAccount);

        boolean suspicious = isSuspiciousTransaction(lockedAccount.getId(), amount);
        Transaction txn = buildTransaction(
                BankingUtils.generateTransactionRef(),
                normalizeIdempotencyKey(request.idempotencyKey()),
                lockedAccount,
                null,
                TransactionType.DEPOSIT,
                TransactionDirection.CREDIT,
                amount,
                newBalance,
                request.remarks() != null && !request.remarks().isBlank() ? request.remarks().trim() : "Cash Deposit",
                channel,
                suspicious
        );
        txn = transactionRepository.save(txn);

        User user = lockedAccount.getCustomer().getUser();
        notificationService.notify(user, "Account Credited",
                "INR " + amount + " deposited to " + BankingUtils.maskAccountNumber(lockedAccount.getAccountNumber())
                        + ". Available balance: INR " + newBalance,
                NotificationCategory.TRANSACTION);
        auditLogService.log(userId, user.getUsername(), user.getRole().name(),
                "CASH_DEPOSIT", "TRANSACTION", txn.getTransactionRef(),
                "Deposited INR " + amount + " via " + channel, "SUCCESS");

        return DtoMapper.toTransactionDto(txn);
    }

    @Override
    @Transactional
    public TransactionDto withdraw(Long userId, WithdrawRequest request, TransactionChannel channel) {
        checkIdempotency(request.idempotencyKey());
        BankAccount primary = accountService.getPrimaryAccountByUserId(userId);
        BankAccount lockedAccount = bankAccountRepository.findByIdForUpdate(primary.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        ensureAccountActive(lockedAccount, "Account is not active for withdrawals");

        AtmCard card = atmCardRepository.findByAccountId(lockedAccount.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ATM card not found"));
        pinService.verifyPin(card, request.pin());

        BigDecimal amount = validatePositiveAmount(request.amount());
        ensureSufficientBalance(lockedAccount, amount);
        ensureDailyLimitNotExceeded(lockedAccount, TransactionType.WITHDRAWAL, amount, lockedAccount.getDailyWithdrawalLimit());

        BigDecimal newBalance = lockedAccount.getBalance().subtract(amount);
        lockedAccount.setBalance(newBalance);
        bankAccountRepository.save(lockedAccount);

        boolean suspicious = isSuspiciousTransaction(lockedAccount.getId(), amount);
        Transaction txn = buildTransaction(
                BankingUtils.generateTransactionRef(),
                normalizeIdempotencyKey(request.idempotencyKey()),
                lockedAccount,
                null,
                TransactionType.WITHDRAWAL,
                TransactionDirection.DEBIT,
                amount,
                newBalance,
                request.remarks() != null && !request.remarks().isBlank() ? request.remarks().trim() : "Cash Withdrawal",
                channel,
                suspicious
        );
        txn = transactionRepository.save(txn);

        User user = lockedAccount.getCustomer().getUser();
        notificationService.notify(user, "Cash Withdrawal",
                "INR " + amount + " withdrawn via " + channel + ". Available balance: INR " + newBalance,
                NotificationCategory.TRANSACTION);
        if (suspicious) {
            notificationService.notify(user, "High-Value Alert",
                    "High-value withdrawal of INR " + amount + " detected (Ref: " + txn.getTransactionRef() + ").",
                    NotificationCategory.SECURITY);
        }
        auditLogService.log(userId, user.getUsername(), user.getRole().name(),
                "CASH_WITHDRAWAL", "TRANSACTION", txn.getTransactionRef(),
                "Withdrew INR " + amount + " via " + channel, "SUCCESS");

        return DtoMapper.toTransactionDto(txn);
    }

    @Override
    @Transactional
    public TransactionDto transfer(Long userId, TransferRequest request) {
        checkIdempotency(request.idempotencyKey());
        BankAccount senderPrimary = accountService.getPrimaryAccountByUserId(userId);
        String targetAccountNum = request.beneficiaryAccountNumber().trim();

        if (senderPrimary.getAccountNumber().equals(targetAccountNum)) {
            throw new BadRequestException("SELF_TRANSFER_NOT_ALLOWED", "Cannot transfer funds to your own source account");
        }

        BankAccount targetLookup = bankAccountRepository.findByAccountNumber(targetAccountNum)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary account number not found: " + targetAccountNum));

        // Deterministic lock ordering by DB id prevents deadlocks during concurrent bidirectional transfers
        BankAccount senderLocked;
        BankAccount receiverLocked;
        if (senderPrimary.getId() < targetLookup.getId()) {
            senderLocked = bankAccountRepository.findByIdForUpdate(senderPrimary.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sender account not found"));
            receiverLocked = bankAccountRepository.findByIdForUpdate(targetLookup.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Beneficiary account not found"));
        } else {
            receiverLocked = bankAccountRepository.findByIdForUpdate(targetLookup.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Beneficiary account not found"));
            senderLocked = bankAccountRepository.findByIdForUpdate(senderPrimary.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sender account not found"));
        }

        ensureAccountActive(senderLocked, "Your account is not active for transfers");
        ensureAccountActive(receiverLocked, "Beneficiary account is inactive or frozen");

        AtmCard card = atmCardRepository.findByAccountId(senderLocked.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ATM card not found"));
        pinService.verifyPin(card, request.pin());

        BigDecimal amount = validatePositiveAmount(request.amount());
        ensureSufficientBalance(senderLocked, amount);
        ensureDailyLimitNotExceeded(senderLocked, TransactionType.TRANSFER_OUT, amount, senderLocked.getDailyTransferLimit());

        BigDecimal senderNewBalance = senderLocked.getBalance().subtract(amount);
        BigDecimal receiverNewBalance = receiverLocked.getBalance().add(amount);
        senderLocked.setBalance(senderNewBalance);
        receiverLocked.setBalance(receiverNewBalance);
        bankAccountRepository.save(senderLocked);
        bankAccountRepository.save(receiverLocked);

        boolean suspicious = isSuspiciousTransaction(senderLocked.getId(), amount);
        String baseRef = BankingUtils.generateTransactionRef();
        String remarks = request.remarks() != null && !request.remarks().isBlank()
                ? request.remarks().trim() : "Fund Transfer";

        Transaction debitTxn = buildTransaction(
                baseRef,
                normalizeIdempotencyKey(request.idempotencyKey()),
                senderLocked,
                receiverLocked.getAccountNumber(),
                TransactionType.TRANSFER_OUT,
                TransactionDirection.DEBIT,
                amount,
                senderNewBalance,
                remarks + " (To " + receiverLocked.getCustomer().getFullName() + ")",
                TransactionChannel.WEB,
                suspicious
        );
        debitTxn = transactionRepository.save(debitTxn);

        Transaction creditTxn = buildTransaction(
                baseRef + "-CR",
                null,
                receiverLocked,
                senderLocked.getAccountNumber(),
                TransactionType.TRANSFER_IN,
                TransactionDirection.CREDIT,
                amount,
                receiverNewBalance,
                remarks + " (From " + senderLocked.getCustomer().getFullName() + ")",
                TransactionChannel.WEB,
                suspicious
        );
        transactionRepository.save(creditTxn);

        User senderUser = senderLocked.getCustomer().getUser();
        User receiverUser = receiverLocked.getCustomer().getUser();
        notificationService.notify(senderUser, "Fund Transfer Sent",
                "INR " + amount + " transferred to " + BankingUtils.maskAccountNumber(receiverLocked.getAccountNumber())
                        + " (Ref: " + baseRef + "). Balance: INR " + senderNewBalance,
                NotificationCategory.TRANSACTION);
        notificationService.notify(receiverUser, "Fund Transfer Received",
                "INR " + amount + " received from " + BankingUtils.maskAccountNumber(senderLocked.getAccountNumber())
                        + " (Ref: " + baseRef + "). Balance: INR " + receiverNewBalance,
                NotificationCategory.TRANSACTION);
        if (suspicious) {
            notificationService.notify(senderUser, "Suspicious Activity Flagged",
                    "Transfer of INR " + amount + " (Ref: " + baseRef + ") has been flagged for compliance review.",
                    NotificationCategory.SECURITY);
        }

        auditLogService.log(userId, senderUser.getUsername(), senderUser.getRole().name(),
                "FUND_TRANSFER", "TRANSACTION", baseRef,
                "Transferred INR " + amount + " to " + receiverLocked.getAccountNumber(), "SUCCESS");

        return DtoMapper.toTransactionDto(debitTxn);
    }

    @Override
    @Transactional(readOnly = true)
    public BeneficiaryVerifyResponse verifyBeneficiaryAccount(Long userId, String accountNumber) {
        BankAccount own = accountService.getPrimaryAccountByUserId(userId);
        String trimmed = accountNumber.trim();
        if (own.getAccountNumber().equals(trimmed)) {
            throw new BadRequestException("SELF_TRANSFER_NOT_ALLOWED", "Cannot verify your own account as a beneficiary");
        }
        BankAccount beneficiary = bankAccountRepository.findByAccountNumber(trimmed)
                .orElseThrow(() -> new ResourceNotFoundException("No SmartBank account found with number: " + trimmed));
        return new BeneficiaryVerifyResponse(
                beneficiary.getAccountNumber(),
                beneficiary.getCustomer().getFullName(),
                "SmartBank",
                beneficiary.getIfscCode(),
                beneficiary.getBranchName(),
                beneficiary.getStatus().name()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDto> getMiniStatement(Long userId) {
        BankAccount account = accountService.getPrimaryAccountByUserId(userId);
        return transactionRepository.findTop10ByAccountIdOrderByCreatedAtDescIdDesc(account.getId())
                .stream()
                .map(DtoMapper::toTransactionDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionDto> getTransactionHistory(
            Long userId, TransactionType type, String txnRef,
            LocalDate startDate, LocalDate endDate, int page, int size) {
        BankAccount account = accountService.getPrimaryAccountByUserId(userId);
        LocalDateTime start = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime end = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        Page<Transaction> results = transactionRepository.filterAccountTransactions(
                account.getId(), type, txnRef != null ? txnRef.trim() : null,
                start, end, PageRequest.of(page, size));
        List<TransactionDto> items = results.getContent().stream().map(DtoMapper::toTransactionDto).toList();
        return DtoMapper.toPageResponse(results, items);
    }

    private void checkIdempotency(String idempotencyKey) {
        String key = normalizeIdempotencyKey(idempotencyKey);
        if (key != null && transactionRepository.findByIdempotencyKey(key).isPresent()) {
            throw new DuplicateTransactionException("This transaction request has already been processed.");
        }
    }

    private String normalizeIdempotencyKey(String key) {
        return (key != null && !key.isBlank()) ? key.trim() : null;
    }

    private void ensureAccountActive(BankAccount account, String message) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountInactiveException(message + " (status: " + account.getStatus() + ")");
        }
    }

    private BigDecimal validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("INVALID_AMOUNT", "Transaction amount must be greater than zero");
        }
        return amount;
    }

    private void ensureSufficientBalance(BankAccount account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance. Available: INR " + account.getBalance());
        }
    }

    private void ensureDailyLimitNotExceeded(BankAccount account, TransactionType type, BigDecimal amount, BigDecimal limit) {
        BigDecimal usedToday = transactionRepository.sumAmountByAccountAndTypeSince(
                account.getId(), type, LocalDate.now().atStartOfDay());
        if (usedToday.add(amount).compareTo(limit) > 0) {
            throw new LimitExceededException("Daily limit of INR " + limit + " exceeded. Already used today: INR " + usedToday);
        }
    }

    private boolean isSuspiciousTransaction(Long accountId, BigDecimal amount) {
        if (amount.compareTo(suspiciousThreshold) >= 0) {
            return true;
        }
        long recentDebits = transactionRepository.countRecentDebits(accountId, LocalDateTime.now().minusMinutes(5));
        return recentDebits >= 4;
    }

    private Transaction buildTransaction(
            String ref, String idempotencyKey, BankAccount account, String counterparty,
            TransactionType type, TransactionDirection direction, BigDecimal amount,
            BigDecimal balanceAfter, String remarks, TransactionChannel channel, boolean suspicious) {
        Transaction txn = new Transaction();
        txn.setTransactionRef(ref);
        txn.setIdempotencyKey(idempotencyKey);
        txn.setAccount(account);
        txn.setCounterpartyAccountNumber(counterparty);
        txn.setTransactionType(type);
        txn.setDirection(direction);
        txn.setAmount(amount);
        txn.setBalanceAfter(balanceAfter);
        txn.setRemarks(remarks);
        txn.setChannel(channel);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setFlaggedSuspicious(suspicious);
        return txn;
    }
}
