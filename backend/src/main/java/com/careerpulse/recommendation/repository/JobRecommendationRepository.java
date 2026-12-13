package com.careerpulse.recommendation.repository;

import com.careerpulse.recommendation.entity.JobRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobRecommendationRepository extends JpaRepository<JobRecommendation, Long> {
    List<JobRecommendation> findByUserIdOrderByCompatibilityScoreDesc(Long userId);
    Optional<JobRecommendation> findByUserIdAndJobId(Long userId, Long jobId);
    long countByUserIdAndCompatibilityScoreGreaterThanEqual(Long userId, int minScore);
}
