package com.smartbank.dto.notification;

import com.smartbank.dto.transaction.PageResponse;

public record NotificationPageResponse(
        long unreadCount,
        PageResponse<NotificationDto> notifications
) {}
