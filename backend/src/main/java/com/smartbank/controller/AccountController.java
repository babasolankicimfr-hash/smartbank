package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.account.AccountSummaryDto;
import com.smartbank.dto.account.DashboardSummaryDto;
import com.smartbank.dto.account.ProfileDto;
import com.smartbank.dto.account.UpdateProfileRequest;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Customer Accounts", description = "Dashboard summary, balance enquiry, and profile management")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get complete customer dashboard data including analytics and recent transactions")
    public ResponseEntity<ApiResponse<DashboardSummaryDto>> getDashboard() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Dashboard loaded", accountService.getDashboardSummary(userId)));
    }

    @GetMapping("/summary")
    @Operation(summary = "Balance enquiry and daily limit status refreshed from database")
    public ResponseEntity<ApiResponse<AccountSummaryDto>> getSummary() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Account summary fetched", accountService.getAccountSummary(userId)));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get customer profile details")
    public ResponseEntity<ApiResponse<ProfileDto>> getProfile() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Profile fetched", accountService.getProfile(userId)));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update customer profile details")
    public ResponseEntity<ApiResponse<ProfileDto>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", accountService.updateProfile(userId, request)));
    }
}
