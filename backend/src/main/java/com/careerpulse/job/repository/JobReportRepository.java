package com.careerpulse.job.repository;

import com.careerpulse.job.entity.JobReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobReportRepository extends JpaRepository<JobReport, Long> {
    Page<JobReport> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(String status);
}
