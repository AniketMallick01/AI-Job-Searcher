package com.careerpulse.job.repository;

import com.careerpulse.job.entity.JobCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobCategoryRepository extends JpaRepository<JobCategory, Long> {
    Optional<JobCategory> findBySlug(String slug);
    Optional<JobCategory> findByNameIgnoreCase(String name);
    List<JobCategory> findAllByOrderByNameAsc();
}
