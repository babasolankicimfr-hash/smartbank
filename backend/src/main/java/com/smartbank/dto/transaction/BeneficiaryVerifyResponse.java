package com.smartbank.dto.transaction;

public record BeneficiaryVerifyResponse(
        String accountNumber,
        String accountHolderName,
        String bankName,
        String ifscCode,
        String branchName,
        String accountStatus
) {}
