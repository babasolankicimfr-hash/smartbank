package com.smartbank.repository;

import com.smartbank.entity.BankAnnouncement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BankAnnouncementRepository extends JpaRepository<BankAnnouncement, Long> {
    List<BankAnnouncement> findByActiveTrueOrderByCreatedAtDesc();
}
