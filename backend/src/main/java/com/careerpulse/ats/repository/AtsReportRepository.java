package com.careerpulse.ats.repository;

import com.careerpulse.ats.entity.AtsReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AtsReportRepository extends JpaRepository<AtsReport, Long> {
    List<AtsReport> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<AtsReport> findByIdAndUserId(Long id, Long userId);
}
