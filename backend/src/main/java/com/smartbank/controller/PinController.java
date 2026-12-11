package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.atm.CardStatusDto;
import com.smartbank.dto.atm.ChangePinRequest;
import com.smartbank.dto.atm.SetPinRequest;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.PinService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pin")
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "ATM PIN Management", description = "Set, change, and view ATM card PIN status")
public class PinController {

    private final PinService pinService;

    public PinController(PinService pinService) {
        this.pinService = pinService;
    }

    @GetMapping("/status")
    @Operation(summary = "Get ATM card and PIN configuration status")
    public ResponseEntity<ApiResponse<CardStatusDto>> getCardStatus() {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Card status fetched", pinService.getCardStatus(userId)));
    }

    @PostMapping("/set")
    @Operation(summary = "Set initial 4-digit ATM PIN")
    public ResponseEntity<ApiResponse<Void>> setPin(@Valid @RequestBody SetPinRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        pinService.setInitialPin(userId, request);
        return ResponseEntity.ok(ApiResponse.ok("ATM PIN set successfully", null));
    }

    @PutMapping("/change")
    @Operation(summary = "Change existing 4-digit ATM PIN")
    public ResponseEntity<ApiResponse<Void>> changePin(@Valid @RequestBody ChangePinRequest request) {
        Long userId = SecurityUtils.currentUser().getUserId();
        pinService.changePin(userId, request);
        return ResponseEntity.ok(ApiResponse.ok("ATM PIN changed successfully", null));
    }
}
