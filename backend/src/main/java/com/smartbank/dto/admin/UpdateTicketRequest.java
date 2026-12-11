package com.smartbank.dto.admin;

import com.smartbank.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTicketRequest(
        @NotNull(message = "Status is required")
        TicketStatus status,

        @Size(max = 600)
        String adminResponse
) {}
