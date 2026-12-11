package com.smartbank.controller;

import com.smartbank.dto.ApiResponse;
import com.smartbank.dto.notification.NotificationPageResponse;
import com.smartbank.security.SecurityUtils;
import com.smartbank.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Customer transaction and security notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "List notifications for current user")
    public ResponseEntity<ApiResponse<NotificationPageResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        Long userId = SecurityUtils.currentUser().getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Notifications fetched",
                notificationService.getMyNotifications(userId, page, Math.min(size, 50))));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long id) {
        Long userId = SecurityUtils.currentUser().getUserId();
        notificationService.markAsRead(userId, id);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read", null));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<Void>> markAllRead() {
        Long userId = SecurityUtils.currentUser().getUserId();
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read", null));
    }
}
