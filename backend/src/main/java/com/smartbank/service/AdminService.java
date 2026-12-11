package com.smartbank.service;

import com.smartbank.dto.admin.*;
import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.transaction.PageResponse;
import com.smartbank.enums.TransactionType;

import java.util.List;

public interface AdminService {
    AdminDashboardStatsDto getDashboardStats();
    PageResponse<AdminCustomerDto> getCustomers(String query, int page, int size);
    AdminCustomerDto getCustomerDetails(Long customerDbId);
    AdminCustomerDto updateAccountStatus(Long accountId, UpdateAccountStatusRequest request, Long adminUserId, String adminIdentifier);
    PageResponse<AdminTransactionDto> getTransactions(boolean suspiciousOnly, TransactionType type, String query, int page, int size);
    PageResponse<AuditLogDto> getAuditLogs(int page, int size);
    AnnouncementDto createAnnouncement(CreateAnnouncementRequest request, Long adminUserId, String adminIdentifier);
    List<SupportTicketDto> getAllSupportTickets();
    SupportTicketDto updateSupportTicket(Long ticketId, UpdateTicketRequest request, Long adminUserId, String adminIdentifier);
}
