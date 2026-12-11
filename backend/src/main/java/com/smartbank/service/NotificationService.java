package com.smartbank.service;

import com.smartbank.dto.notification.NotificationPageResponse;
import com.smartbank.entity.User;
import com.smartbank.enums.NotificationCategory;

public interface NotificationService {
    void notify(User user, String title, String message, NotificationCategory category);
    NotificationPageResponse getMyNotifications(Long userId, int page, int size);
    void markAsRead(Long userId, Long notificationId);
    void markAllAsRead(Long userId);
}
