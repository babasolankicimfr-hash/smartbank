package com.smartbank.dto.beneficiary;

import java.time.LocalDateTime;

public record BeneficiaryDto(
        Long id,
        String beneficiaryName,
        String accountNumber,
        String maskedAccountNumber,
        String bankName,
        String ifscCode,
        String nickname,
        boolean verified,
        LocalDateTime createdAt
) {}
