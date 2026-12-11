package com.smartbank.service;

import com.smartbank.dto.beneficiary.BeneficiaryDto;
import com.smartbank.dto.beneficiary.BeneficiaryRequest;

import java.util.List;

public interface BeneficiaryService {
    List<BeneficiaryDto> getMyBeneficiaries(Long userId);
    BeneficiaryDto addBeneficiary(Long userId, BeneficiaryRequest request);
    void removeBeneficiary(Long userId, Long beneficiaryId);
}
