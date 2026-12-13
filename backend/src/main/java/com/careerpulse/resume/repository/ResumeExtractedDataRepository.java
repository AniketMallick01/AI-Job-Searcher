package com.careerpulse.resume.repository;

import com.careerpulse.resume.entity.ResumeExtractedData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResumeExtractedDataRepository extends JpaRepository<ResumeExtractedData, Long> {
    Optional<ResumeExtractedData> findByResumeId(Long resumeId);
}
