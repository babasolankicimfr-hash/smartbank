package com.smartbank.service.impl;

import com.smartbank.dto.notification.NotificationDto;
import com.smartbank.dto.notification.NotificationPageResponse;
import com.smartbank.entity.Notification;
import com.smartbank.entity.User;
import com.smartbank.enums.NotificationCategory;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.NotificationRepository;
import com.smartbank.service.NotificationService;
import com.smartbank.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void notify(User user, String title, String message, NotificationCategory category) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setCategory(category);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationPageResponse getMyNotifications(Long userId, int page, int size) {
        Page<Notification> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));
        List<NotificationDto> items = result.getContent().stream()
                .map(DtoMapper::toNotificationDto)
                .toList();
        long unread = notificationRepository.countByUserIdAndReadFalse(userId);
        return new NotificationPageResponse(unread, DtoMapper.toPageResponse(result, items));
    }

    @Override
    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllReadByUserId(userId);
    }
}
