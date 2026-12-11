package com.smartbank.dto.notification;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        String title,
        String message,
        String category,
        boolean read,
        LocalDateTime createdAt
) {}
