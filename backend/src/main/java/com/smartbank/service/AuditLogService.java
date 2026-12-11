package com.smartbank.service;

public interface AuditLogService {
    void log(Long actorUserId, String actorIdentifier, String actorRole,
             String action, String resourceType, String resourceId,
             String details, String status);
}
