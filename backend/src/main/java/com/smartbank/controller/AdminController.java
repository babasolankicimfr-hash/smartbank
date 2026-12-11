package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.admin.*;
import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.transaction.PageResponse;
import com.smartbank.enums.TransactionType;
import com.smartbank.security.AuthenticatedUser;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Operations", description = "Bank administration, customer monitoring, suspicious activity, and audit logs")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get bank-wide admin statistics and suspicious transaction alerts")
    public ResponseEntity<ApiResponse<AdminDashboardStatsDto>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok("Admin stats loaded", adminService.getDashboardStats()));
    }

    @GetMapping("/customers")
    @Operation(summary = "Search and paginate registered customers (excludes sensitive secrets)")
    public ResponseEntity<ApiResponse<PageResponse<AdminCustomerDto>>> getCustomers(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Customers fetched", adminService.getCustomers(query, page, Math.min(size, 50))));
    }

    @GetMapping("/customers/{customerDbId}")
    @Operation(summary = "View single customer account details")
    public ResponseEntity<ApiResponse<AdminCustomerDto>> getCustomerDetails(@PathVariable Long customerDbId) {
        return ResponseEntity.ok(ApiResponse.ok("Customer details fetched", adminService.getCustomerDetails(customerDbId)));
    }

    @PatchMapping("/accounts/{accountId}/status")
    @Operation(summary = "Activate, deactivate, or freeze a customer bank account")
    public ResponseEntity<ApiResponse<AdminCustomerDto>> updateAccountStatus(
            @PathVariable Long accountId,
            @Valid @RequestBody UpdateAccountStatusRequest request) {
        AuthenticatedUser admin = SecurityUtils.currentUser();
        AdminCustomerDto updated = adminService.updateAccountStatus(accountId, request, admin.getUserId(), admin.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Account status updated", updated));
    }

    @GetMapping("/transactions")
    @Operation(summary = "Monitor bank transactions and filter suspicious patterns")
    public ResponseEntity<ApiResponse<PageResponse<AdminTransactionDto>>> getTransactions(
            @RequestParam(defaultValue = "false") boolean suspiciousOnly,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Transactions fetched",
                adminService.getTransactions(suspiciousOnly, type, query, page, Math.min(size, 50))));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "View system audit logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogDto>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Audit logs fetched", adminService.getAuditLogs(page, Math.min(size, 50))));
    }

    @PostMapping("/announcements")
    @Operation(summary = "Publish a new bank announcement")
    public ResponseEntity<ApiResponse<AnnouncementDto>> createAnnouncement(
            @Valid @RequestBody CreateAnnouncementRequest request) {
        AuthenticatedUser admin = SecurityUtils.currentUser();
        AnnouncementDto created = adminService.createAnnouncement(request, admin.getUserId(), admin.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Announcement published", created));
    }

    @GetMapping("/support-tickets")
    @Operation(summary = "List all customer support tickets")
    public ResponseEntity<ApiResponse<List<SupportTicketDto>>> getSupportTickets() {
        return ResponseEntity.ok(ApiResponse.ok("Support tickets fetched", adminService.getAllSupportTickets()));
    }

    @PatchMapping("/support-tickets/{ticketId}")
    @Operation(summary = "Update support ticket status and response")
    public ResponseEntity<ApiResponse<SupportTicketDto>> updateSupportTicket(
            @PathVariable Long ticketId,
            @Valid @RequestBody UpdateTicketRequest request) {
        AuthenticatedUser admin = SecurityUtils.currentUser();
        return ResponseEntity.ok(ApiResponse.ok("Support ticket updated",
                adminService.updateSupportTicket(ticketId, request, admin.getUserId(), admin.getUsername())));
    }
}
