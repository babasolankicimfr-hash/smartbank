package com.smartbank.dto.support;

import java.time.LocalDateTime;

public record SupportTicketDto(
        Long id,
        String ticketRef,
        String customerName,
        String customerId,
        String subject,
        String category,
        String description,
        String status,
        String adminResponse,
        LocalDateTime createdAt
) {}
