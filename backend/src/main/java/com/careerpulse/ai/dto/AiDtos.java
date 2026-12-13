package com.careerpulse.ai.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class AiDtos {

    public record ParsedResumeResult(
            String candidateName,
            String email,
            String phone,
            String location,
            String summary,
            List<String> skills,
            List<String> softSkills,
            List<ParsedEducation> education,
            List<ParsedExperience> experience,
            List<ParsedProject> projects,
            List<String> certifications,
            List<String> suggestedRoles,
            String aiProvider,
            int confidenceScore
    ) {}

    public record ParsedEducation(String institution, String degree, String fieldOfStudy, String period, String grade) {}
    public record ParsedExperience(String company, String title, String period, String description) {}
    public record ParsedProject(String title, String techStack, String description) {}

    public static class ImproveResumeRequest {
        @NotBlank(message = "Action type is required")
        private String actionType; // SUMMARY, EXPERIENCE_BULLETS, PROJECT_DESCRIPTION, CAREER_OBJECTIVE, KEYWORD_OPTIMIZE, GRAMMAR_AUDIT
        @NotBlank(message = "Source content is required")
        private String sourceText;
        private String targetJobTitle;
        private String targetJobDescription;
        private List<String> candidateSkills;

        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public String getSourceText() { return sourceText; }
        public void setSourceText(String sourceText) { this.sourceText = sourceText; }
        public String getTargetJobTitle() { return targetJobTitle; }
        public void setTargetJobTitle(String targetJobTitle) { this.targetJobTitle = targetJobTitle; }
        public String getTargetJobDescription() { return targetJobDescription; }
        public void setTargetJobDescription(String targetJobDescription) { this.targetJobDescription = targetJobDescription; }
        public List<String> getCandidateSkills() { return candidateSkills; }
        public void setCandidateSkills(List<String> candidateSkills) { this.candidateSkills = candidateSkills; }
    }

    public record ImproveResumeResponse(
            String actionType,
            String improvedText,
            List<String> bulletSuggestions,
            List<String> recommendedKeywordsToWeave,
            List<String> grammarAndReadabilityNotes,
            String groundingNotice,
            String aiProvider,
            boolean fallbackUsed
    ) {}
}
