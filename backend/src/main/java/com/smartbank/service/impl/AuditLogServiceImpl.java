package com.smartbank.service.impl;

import com.smartbank.entity.AuditLog;
import com.smartbank.repository.AuditLogRepository;
import com.smartbank.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogServiceImpl.class);
    private final AuditLogRepository auditLogRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Long actorUserId, String actorIdentifier, String actorRole,
                    String action, String resourceType, String resourceId,
                    String details, String status) {
        AuditLog entry = new AuditLog();
        entry.setActorUserId(actorUserId);
        entry.setActorIdentifier(actorIdentifier != null ? actorIdentifier : "SYSTEM");
        entry.setActorRole(actorRole != null ? actorRole : "SYSTEM");
        entry.setAction(action);
        entry.setResourceType(resourceType);
        entry.setResourceId(resourceId);
        entry.setDetails(details);
        entry.setIpAddress(resolveClientIp());
        entry.setStatus(status != null ? status : "SUCCESS");
        auditLogRepository.save(entry);
        log.info("AUDIT [{}] actor={} resource={}:{} status={}", action, entry.getActorIdentifier(), resourceType, resourceId, entry.getStatus());
    }

    private String resolveClientIp() {
        try {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest req = attrs.getRequest();
                String forwarded = req.getHeader("X-Forwarded-For");
                return (forwarded != null && !forwarded.isBlank()) ? forwarded.split(",")[0].trim() : req.getRemoteAddr();
            }
        } catch (Exception ignored) {
            // Context unavailable outside HTTP request
        }
        return "INTERNAL";
    }
}
