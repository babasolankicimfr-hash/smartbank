package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.account.AccountSummaryDto;
import com.smartbank.dto.atm.AtmAuthRequest;
import com.smartbank.dto.atm.AtmAuthResponse;
import com.smartbank.dto.atm.ChangePinRequest;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.dto.transaction.WithdrawRequest;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.AtmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/atm")
@Tag(name = "ATM Machine Mode", description = "Virtual ATM authentication and terminal operations")
public class AtmController {

    private final AtmService atmService;

    public AtmController(AtmService atmService) {
        this.atmService = atmService;
    }

    @PostMapping("/authenticate")
    @Operation(summary = "Authenticate virtual ATM card or account number with 4-digit PIN")
    public ResponseEntity<ApiResponse<AtmAuthResponse>> authenticate(@Valid @RequestBody AtmAuthRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("ATM session authenticated", atmService.authenticateAtm(request)));
    }

    @GetMapping("/balance")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "ATM Balance Enquiry")
    public ResponseEntity<ApiResponse<AccountSummaryDto>> balance() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Balance retrieved", atmService.getAtmBalance(userId)));
    }

    @PostMapping("/withdraw")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "ATM Cash Withdrawal")
    public ResponseEntity<ApiResponse<TransactionDto>> withdraw(@Valid @RequestBody WithdrawRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Please collect your cash", atmService.atmWithdraw(userId, request)));
    }

    @GetMapping("/mini-statement")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "ATM Mini Statement")
    public ResponseEntity<ApiResponse<List<TransactionDto>>> miniStatement() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Mini statement printed", atmService.atmMiniStatement(userId)));
    }

    @PutMapping("/change-pin")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "ATM PIN Change")
    public ResponseEntity<ApiResponse<Void>> changePin(@Valid @RequestBody ChangePinRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        atmService.atmChangePin(userId, request);
        return ResponseEntity.ok(ApiResponse.ok("PIN updated successfully", null));
    }
}
