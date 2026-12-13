package com.careerpulse.recommendation.dto;

import com.careerpulse.job.dto.JobDtos.JobResponse;
import java.time.LocalDateTime;
import java.util.List;

public class RecommendationDtos {

    public record RecommendationResponse(
            Long id,
            JobResponse job,
            int compatibilityScore,
            int skillsScore,
            int experienceScore,
            int educationScore,
            int preferenceScore,
            List<String> matchedSkills,
            List<String> missingSkills,
            String explanation,
            String improvementTips,
            LocalDateTime calculatedAt
    ) {}
}
