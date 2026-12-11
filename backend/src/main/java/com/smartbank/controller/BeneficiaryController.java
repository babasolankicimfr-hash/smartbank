package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.beneficiary.BeneficiaryDto;
import com.smartbank.dto.beneficiary.BeneficiaryRequest;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.BeneficiaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/beneficiaries")
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Beneficiaries", description = "Manage saved transfer beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @GetMapping
    @Operation(summary = "List saved beneficiaries")
    public ResponseEntity<ApiResponse<List<BeneficiaryDto>>> list() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Beneficiaries fetched", beneficiaryService.getMyBeneficiaries(userId)));
    }

    @PostMapping
    @Operation(summary = "Add a verified beneficiary")
    public ResponseEntity<ApiResponse<BeneficiaryDto>> add(@Valid @RequestBody BeneficiaryRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        BeneficiaryDto created = beneficiaryService.addBeneficiary(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Beneficiary added successfully", created));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a saved beneficiary")
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable Long id) {
        Long userId = SecurityUtils.currentUser().getUserId();
        beneficiaryService.removeBeneficiary(userId, id);
        return ResponseEntity.ok(ApiResponse.ok("Beneficiary removed", null));
    }
}
