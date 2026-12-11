package com.smartbank.dto.beneficiary;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BeneficiaryRequest(
        @NotBlank(message = "Beneficiary name is required")
        @Size(max = 120)
        String beneficiaryName,

        @NotBlank(message = "Account number is required")
        @Size(min = 8, max = 20)
        String accountNumber,

        @Size(max = 100)
        String bankName,

        @Size(max = 20)
        String ifscCode,

        @Size(max = 60)
        String nickname
) {}
