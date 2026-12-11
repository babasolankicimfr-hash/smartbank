package com.smartbank.service;

import com.smartbank.enums.TransactionType;

import java.time.LocalDate;

public interface StatementExportService {
    byte[] exportCsv(Long userId, TransactionType type, String txnRef, LocalDate startDate, LocalDate endDate);
    byte[] exportPdf(Long userId, TransactionType type, String txnRef, LocalDate startDate, LocalDate endDate);
}
