package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.support.SupportTicketRequest;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.SupportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Announcements & Support", description = "Bank announcements and customer support tickets")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping("/api/announcements")
    @Operation(summary = "Get active bank service announcements")
    public ResponseEntity<ApiResponse<List<AnnouncementDto>>> getAnnouncements() {
        return ResponseEntity.ok(ApiResponse.ok("Announcements fetched", supportService.getActiveAnnouncements()));
    }

    @PostMapping("/api/support/tickets")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Submit a customer support request")
    public ResponseEntity<ApiResponse<SupportTicketDto>> createTicket(@Valid @RequestBody SupportTicketRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Support ticket created", supportService.createTicket(userId, request)));
    }

    @GetMapping("/api/support/tickets")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "View customer support tickets")
    public ResponseEntity<ApiResponse<List<SupportTicketDto>>> getMyTickets() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Support tickets fetched", supportService.getMyTickets(userId)));
    }
}
