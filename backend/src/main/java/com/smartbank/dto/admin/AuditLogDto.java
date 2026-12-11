package com.smartbank.dto.admin;

import java.time.LocalDateTime;

public record AuditLogDto(
        Long id,
        String actorIdentifier,
        String actorRole,
        String action,
        String resourceType,
        String resourceId,
        String details,
        String ipAddress,
        String status,
        LocalDateTime createdAt
) {}
