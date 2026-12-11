package com.smartbank.dto.support;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportTicketRequest(
        @NotBlank(message = "Subject is required")
        @Size(max = 150)
        String subject,

        @NotBlank(message = "Category is required")
        @Size(max = 40)
        String category,

        @NotBlank(message = "Description is required")
        @Size(max = 1000)
        String description
) {}
