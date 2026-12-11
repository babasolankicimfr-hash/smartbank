package com.smartbank.dto.support;

import java.time.LocalDateTime;

public record AnnouncementDto(
        Long id,
        String title,
        String content,
        String severity,
        LocalDateTime createdAt
) {}
