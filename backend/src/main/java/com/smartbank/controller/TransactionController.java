package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.transaction.*;
import com.smartbank.enums.TransactionChannel;
import com.smartbank.enums.TransactionType;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.StatementExportService;
import com.smartbank.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Transactions", description = "Cash deposits, withdrawals, fund transfers, statements, and exports")
public class TransactionController {

    private final TransactionService transactionService;
    private final StatementExportService exportService;

    public TransactionController(TransactionService transactionService, StatementExportService exportService) {
        this.transactionService = transactionService;
        this.exportService = exportService;
    }

    @PostMapping("/deposit")
    @Operation(summary = "Deposit cash into customer account")
    public ResponseEntity<ApiResponse<TransactionDto>> deposit(@Valid @RequestBody DepositRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        TransactionDto dto = transactionService.deposit(userId, request, TransactionChannel.WEB);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Deposit completed successfully", dto));
    }

    @PostMapping("/withdraw")
    @Operation(summary = "Withdraw cash from customer account with PIN verification")
    public ResponseEntity<ApiResponse<TransactionDto>> withdraw(@Valid @RequestBody WithdrawRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        TransactionDto dto = transactionService.withdraw(userId, request, TransactionChannel.WEB);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Withdrawal completed successfully", dto));
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer funds atomically to another SmartBank account")
    public ResponseEntity<ApiResponse<TransactionDto>> transfer(@Valid @RequestBody TransferRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        TransactionDto dto = transactionService.transfer(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fund transfer completed successfully", dto));
    }

    @GetMapping("/verify-beneficiary/{accountNumber}")
    @Operation(summary = "Verify beneficiary account holder details before confirming transfer")
    public ResponseEntity<ApiResponse<BeneficiaryVerifyResponse>> verifyBeneficiary(@PathVariable String accountNumber) {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Beneficiary verified",
                transactionService.verifyBeneficiaryAccount(userId, accountNumber)));
    }

    @GetMapping("/mini-statement")
    @Operation(summary = "Fetch latest 10 transactions")
    public ResponseEntity<ApiResponse<List<TransactionDto>>> miniStatement() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Mini statement retrieved", transactionService.getMiniStatement(userId)));
    }

    @GetMapping("/history")
    @Operation(summary = "Paginated and filtered full transaction history")
    public ResponseEntity<ApiResponse<PageResponse<TransactionDto>>> history(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String txnRef,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = SecurityUtils.currentUser().getUserId();
        PageResponse<TransactionDto> history = transactionService.getTransactionHistory(
                userId, type, txnRef, startDate, endDate, page, Math.min(size, 50));
        return ResponseEntity.ok(ApiResponse.ok("Transaction history retrieved", history));
    }

    @GetMapping("/export/csv")
    @Operation(summary = "Export filtered transaction statement as CSV")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String txnRef,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        Long userId = SecurityUtils.currentUser().getUserId();
        byte[] csv = exportService.exportCsv(userId, type, txnRef, startDate, endDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=smartbank-statement.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/export/pdf")
    @Operation(summary = "Export filtered transaction statement as PDF")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String txnRef,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        Long userId = SecurityUtils.currentUser().getUserId();
        byte[] pdf = exportService.exportPdf(userId, type, txnRef, startDate, endDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=smartbank-statement.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
