package com.smartbank.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAnnouncementRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150)
        String title,

        @NotBlank(message = "Content is required")
        @Size(max = 600)
        String content,

        @NotBlank(message = "Severity is required")
        String severity
) {}
