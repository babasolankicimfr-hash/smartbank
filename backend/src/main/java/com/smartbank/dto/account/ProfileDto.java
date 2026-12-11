package com.smartbank.dto.account;

import java.time.LocalDate;

public record ProfileDto(
        String customerId,
        String fullName,
        String email,
        String phone,
        String address,
        LocalDate dateOfBirth,
        String panNumber,
        String kycStatus,
        String primaryAccountNumber,
        String maskedAccountNumber,
        String accountType,
        String branchName
) {}
