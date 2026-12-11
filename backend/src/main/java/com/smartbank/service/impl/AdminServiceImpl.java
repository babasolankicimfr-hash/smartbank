package com.smartbank.service.impl;

import com.smartbank.dto.admin.*;
import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.transaction.PageResponse;
import com.smartbank.entity.*;
import com.smartbank.enums.AccountStatus;
import com.smartbank.enums.NotificationCategory;
import com.smartbank.enums.TransactionType;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.*;
import com.smartbank.service.AdminService;
import com.smartbank.service.AuditLogService;
import com.smartbank.service.NotificationService;
import com.smartbank.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final BankAnnouncementRepository announcementRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public AdminServiceImpl(
            CustomerRepository customerRepository,
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository,
            AuditLogRepository auditLogRepository,
            BankAnnouncementRepository announcementRepository,
            SupportTicketRepository supportTicketRepository,
            NotificationService notificationService,
            AuditLogService auditLogService) {
        this.customerRepository = customerRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.announcementRepository = announcementRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardStatsDto getDashboardStats() {
        long totalCustomers = customerRepository.count();
        long totalAccounts = bankAccountRepository.count();
        long totalTransactions = transactionRepository.count();
        long suspiciousCount = transactionRepository.countByFlaggedSuspiciousTrue();
        BigDecimal totalDeposits = bankAccountRepository.sumAllBalances();

        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (TransactionType type : TransactionType.values()) {
            breakdown.put(type.name(), 0L);
        }
        Page<Transaction> sample = transactionRepository.searchAllTransactions(false, null, null, PageRequest.of(0, 500));
        for (Transaction t : sample.getContent()) {
            breakdown.merge(t.getTransactionType().name(), 1L, Long::sum);
        }

        List<AdminTransactionDto> suspiciousRecent = transactionRepository
                .searchAllTransactions(true, null, null, PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(DtoMapper::toAdminTransactionDto)
                .toList();

        return new AdminDashboardStatsDto(
                totalCustomers,
                totalAccounts,
                totalTransactions,
                suspiciousCount,
                totalDeposits != null ? totalDeposits : BigDecimal.ZERO,
                breakdown,
                suspiciousRecent
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminCustomerDto> getCustomers(String query, int page, int size) {
        Page<Customer> results = customerRepository.searchCustomers(query != null ? query.trim() : null, PageRequest.of(page, size));
        List<AdminCustomerDto> items = results.getContent().stream()
                .map(c -> {
                    BankAccount acc = bankAccountRepository.findFirstByCustomerIdOrderByIdAsc(c.getId()).orElse(null);
                    return DtoMapper.toAdminCustomerDto(c, acc);
                })
                .toList();
        return DtoMapper.toPageResponse(results, items);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminCustomerDto getCustomerDetails(Long customerDbId) {
        Customer customer = customerRepository.findById(customerDbId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        BankAccount account = bankAccountRepository.findFirstByCustomerIdOrderByIdAsc(customer.getId()).orElse(null);
        return DtoMapper.toAdminCustomerDto(customer, account);
    }

    @Override
    @Transactional
    public AdminCustomerDto updateAccountStatus(
            Long accountId, UpdateAccountStatusRequest request, Long adminUserId, String adminIdentifier) {
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        AccountStatus previous = account.getStatus();
        account.setStatus(request.status());
        bankAccountRepository.save(account);

        User customerUser = account.getCustomer().getUser();
        customerUser.setEnabled(request.status() != AccountStatus.INACTIVE);

        notificationService.notify(customerUser, "Account Status Updated",
                "Your account status changed from " + previous + " to " + request.status()
                        + (request.reason() != null && !request.reason().isBlank() ? ". Reason: " + request.reason() : ""),
                NotificationCategory.SECURITY);

        auditLogService.log(adminUserId, adminIdentifier, "ADMIN",
                "UPDATE_ACCOUNT_STATUS", "BANK_ACCOUNT", account.getAccountNumber(),
                "Status changed " + previous + " -> " + request.status(), "SUCCESS");

        return DtoMapper.toAdminCustomerDto(account.getCustomer(), account);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminTransactionDto> getTransactions(
            boolean suspiciousOnly, TransactionType type, String query, int page, int size) {
        Page<Transaction> results = transactionRepository.searchAllTransactions(
                suspiciousOnly, type, query != null ? query.trim() : null, PageRequest.of(page, size));
        List<AdminTransactionDto> items = results.getContent().stream()
                .map(DtoMapper::toAdminTransactionDto)
                .toList();
        return DtoMapper.toPageResponse(results, items);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> getAuditLogs(int page, int size) {
        Page<AuditLog> results = auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        List<AuditLogDto> items = results.getContent().stream().map(DtoMapper::toAuditLogDto).toList();
        return DtoMapper.toPageResponse(results, items);
    }

    @Override
    @Transactional
    public AnnouncementDto createAnnouncement(
            CreateAnnouncementRequest request, Long adminUserId, String adminIdentifier) {
        BankAnnouncement announcement = new BankAnnouncement();
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content().trim());
        announcement.setSeverity(request.severity().trim().toUpperCase());
        announcement.setActive(true);
        announcement = announcementRepository.save(announcement);

        auditLogService.log(adminUserId, adminIdentifier, "ADMIN",
                "CREATE_ANNOUNCEMENT", "ANNOUNCEMENT", announcement.getId().toString(),
                announcement.getTitle(), "SUCCESS");

        return DtoMapper.toAnnouncementDto(announcement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportTicketDto> getAllSupportTickets() {
        return supportTicketRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(DtoMapper::toSupportTicketDto)
                .toList();
    }

    @Override
    @Transactional
    public SupportTicketDto updateSupportTicket(
            Long ticketId, UpdateTicketRequest request, Long adminUserId, String adminIdentifier) {
        SupportTicket ticket = supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket not found"));
        ticket.setStatus(request.status());
        ticket.setAdminResponse(request.adminResponse());
        ticket = supportTicketRepository.save(ticket);

        notificationService.notify(ticket.getCustomer().getUser(),
                "Support Ticket Updated (" + ticket.getTicketRef() + ")",
                "Status: " + ticket.getStatus() + (request.adminResponse() != null ? " - " + request.adminResponse() : ""),
                NotificationCategory.SYSTEM);

        auditLogService.log(adminUserId, adminIdentifier, "ADMIN",
                "UPDATE_SUPPORT_TICKET", "SUPPORT_TICKET", ticket.getTicketRef(),
                "Updated status to " + ticket.getStatus(), "SUCCESS");

        return DtoMapper.toSupportTicketDto(ticket);
    }
}
