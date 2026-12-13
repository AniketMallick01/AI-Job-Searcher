package com.careerpulse.job.repository;

import com.careerpulse.job.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {
    Optional<Job> findBySourceTypeAndExternalJobId(String sourceType, String externalJobId);
    List<Job> findByStatusOrderByPostedAtDesc(String status);
    long countByStatus(String status);
}
