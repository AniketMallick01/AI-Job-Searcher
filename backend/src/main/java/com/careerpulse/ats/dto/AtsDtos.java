package com.careerpulse.ats.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

public class AtsDtos {

    public static class AnalyzeAtsRequest {
        private Long resumeId;
        private Long jobId;
        private String targetJobTitle;
        @NotBlank(message = "Job description is required")
        private String jobDescriptionText;

        public Long getResumeId() { return resumeId; }
        public void setResumeId(Long resumeId) { this.resumeId = resumeId; }
        public Long getJobId() { return jobId; }
        public void setJobId(Long jobId) { this.jobId = jobId; }
        public String getTargetJobTitle() { return targetJobTitle; }
        public void setTargetJobTitle(String targetJobTitle) { this.targetJobTitle = targetJobTitle; }
        public String getJobDescriptionText() { return jobDescriptionText; }
        public void setJobDescriptionText(String jobDescriptionText) { this.jobDescriptionText = jobDescriptionText; }
    }

    public record AtsDetailDto(String detailType, String label, String severity, String message) {}

    public record AtsReportResponse(
            Long id,
            Long resumeId,
            String resumeFileName,
            Long jobId,
            String targetJobTitle,
            int overallScore,
            int skillsScore,
            int keywordScore,
            int experienceScore,
            int educationScore,
            int formattingScore,
            String formattingRating,
            boolean contactValid,
            String aiProvider,
            String summaryFeedback,
            String disclaimer,
            List<String> matchedSkills,
            List<String> missingSkills,
            List<String> matchedKeywords,
            List<String> missingKeywords,
            List<String> sectionChecks,
            List<String> suggestions,
            List<AtsDetailDto> details,
            LocalDateTime createdAt
    ) {}
}
