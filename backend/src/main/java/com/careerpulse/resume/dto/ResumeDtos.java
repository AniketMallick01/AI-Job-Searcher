package com.careerpulse.resume.dto;

import com.careerpulse.ai.dto.AiDtos.ParsedEducation;
import com.careerpulse.ai.dto.AiDtos.ParsedExperience;
import com.careerpulse.ai.dto.AiDtos.ParsedProject;

import java.time.LocalDateTime;
import java.util.List;

public class ResumeDtos {

    public record ResumeResponse(
            Long id,
            int versionNumber,
            String originalFileName,
            String fileType,
            long fileSizeBytes,
            boolean active,
            String parseStatus,
            LocalDateTime createdAt,
            ExtractedDataDto extractedData
    ) {}

    public static class ExtractedDataDto {
        private String candidateName;
        private String email;
        private String phone;
        private String location;
        private String summary;
        private List<String> skills;
        private List<String> careerInterests;
        private List<ParsedEducation> education;
        private List<ParsedExperience> experience;
        private List<ParsedProject> projects;
        private List<String> certifications;
        private String aiProvider;
        private int confidenceScore;
        private boolean userReviewed;

        public String getCandidateName() { return candidateName; }
        public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }
        public List<String> getSkills() { return skills; }
        public void setSkills(List<String> skills) { this.skills = skills; }
        public List<String> getCareerInterests() { return careerInterests; }
        public void setCareerInterests(List<String> careerInterests) { this.careerInterests = careerInterests; }
        public List<ParsedEducation> getEducation() { return education; }
        public void setEducation(List<ParsedEducation> education) { this.education = education; }
        public List<ParsedExperience> getExperience() { return experience; }
        public void setExperience(List<ParsedExperience> experience) { this.experience = experience; }
        public List<ParsedProject> getProjects() { return projects; }
        public void setProjects(List<ParsedProject> projects) { this.projects = projects; }
        public List<String> getCertifications() { return certifications; }
        public void setCertifications(List<String> certifications) { this.certifications = certifications; }
        public String getAiProvider() { return aiProvider; }
        public void setAiProvider(String aiProvider) { this.aiProvider = aiProvider; }
        public int getConfidenceScore() { return confidenceScore; }
        public void setConfidenceScore(int confidenceScore) { this.confidenceScore = confidenceScore; }
        public boolean isUserReviewed() { return userReviewed; }
        public void setUserReviewed(boolean userReviewed) { this.userReviewed = userReviewed; }
    }
}
