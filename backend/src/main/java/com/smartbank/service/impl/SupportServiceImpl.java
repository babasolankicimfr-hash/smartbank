package com.smartbank.service.impl;

import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.support.SupportTicketRequest;
import com.smartbank.entity.Customer;
import com.smartbank.entity.SupportTicket;
import com.smartbank.enums.TicketStatus;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.BankAnnouncementRepository;
import com.smartbank.repository.CustomerRepository;
import com.smartbank.repository.SupportTicketRepository;
import com.smartbank.service.SupportService;
import com.smartbank.util.BankingUtils;
import com.smartbank.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SupportServiceImpl implements SupportService {

    private final BankAnnouncementRepository announcementRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final CustomerRepository customerRepository;

    public SupportServiceImpl(
            BankAnnouncementRepository announcementRepository,
            SupportTicketRepository supportTicketRepository,
            CustomerRepository customerRepository) {
        this.announcementRepository = announcementRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.customerRepository = customerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementDto> getActiveAnnouncements() {
        return announcementRepository.findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(DtoMapper::toAnnouncementDto)
                .toList();
    }

    @Override
    @Transactional
    public SupportTicketDto createTicket(Long userId, SupportTicketRequest request) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        SupportTicket ticket = new SupportTicket();
        ticket.setTicketRef("SUP" + BankingUtils.generateDigits(7));
        ticket.setCustomer(customer);
        ticket.setSubject(request.subject().trim());
        ticket.setCategory(request.category().trim());
        ticket.setDescription(request.description().trim());
        ticket.setStatus(TicketStatus.OPEN);
        ticket = supportTicketRepository.save(ticket);
        return DtoMapper.toSupportTicketDto(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportTicketDto> getMyTickets(Long userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        return supportTicketRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(DtoMapper::toSupportTicketDto)
                .toList();
    }
}
