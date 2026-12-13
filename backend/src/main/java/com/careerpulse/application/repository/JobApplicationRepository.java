package com.careerpulse.application.repository;

import com.careerpulse.application.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);
    Optional<JobApplication> findByUserIdAndJobId(Long userId, Long jobId);
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, String status);
    long countByStatus(String status);
    List<JobApplication> findByReminderSentFalseAndReminderAtBefore(LocalDateTime now);
    Page<JobApplication> findAllByOrderByUpdatedAtDesc(Pageable pageable);
}
