package com.smartbank.service;

import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.support.SupportTicketRequest;

import java.util.List;

public interface SupportService {
    List<AnnouncementDto> getActiveAnnouncements();
    SupportTicketDto createTicket(Long userId, SupportTicketRequest request);
    List<SupportTicketDto> getMyTickets(Long userId);
}
