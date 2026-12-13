package com.careerpulse.job.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class JobDtos {

    public record CompanyDto(
            Long id,
            String name,
            String industry,
            String website,
            String headquarters,
            String companySize,
            String description,
            String logoUrl,
            boolean verified
    ) {}

    public record CategoryDto(Long id, String name, String slug, String description) {}

    public record JobSkillDto(Long skillId, String name, boolean required, int weight) {}

    public record JobResponse(
            Long id,
            String title,
            String slug,
            String description,
            String requirements,
            String responsibilities,
            String location,
            String remoteType,
            String employmentType,
            String experienceLevel,
            int minExperienceYears,
            Integer maxExperienceYears,
            String requiredEducation,
            BigDecimal salaryMin,
            BigDecimal salaryMax,
            String salaryCurrency,
            String applicationUrl,
            String sourceType,
            String status,
            boolean featured,
            LocalDateTime postedAt,
            CompanyDto company,
            CategoryDto category,
            List<JobSkillDto> skills
    ) {}

    public static class SaveJobRequest {
        @NotBlank(message = "Title is required")
        private String title;
        private Long companyId;
        private String companyName;
        private Long categoryId;
        @NotBlank(message = "Description is required")
        private String description;
        private String requirements;
        private String responsibilities;
        @NotBlank(message = "Location is required")
        private String location;
        private String remoteType = "ONSITE";
        private String employmentType = "FULL_TIME";
        private String experienceLevel = "MID";
        private int minExperienceYears = 0;
        private Integer maxExperienceYears;
        private String requiredEducation;
        private BigDecimal salaryMin;
        private BigDecimal salaryMax;
        private String salaryCurrency = "USD";
        private String applicationUrl;
        private String sourceType = "INTERNAL";
        private String status = "ACTIVE";
        private boolean featured = false;
        private List<String> requiredSkills;
        private List<String> preferredSkills;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Long getCompanyId() { return companyId; }
        public void setCompanyId(Long companyId) { this.companyId = companyId; }
        public String getCompanyName() { return companyName; }
        public void setCompanyName(String companyName) { this.companyName = companyName; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getRequirements() { return requirements; }
        public void setRequirements(String requirements) { this.requirements = requirements; }
        public String getResponsibilities() { return responsibilities; }
        public void setResponsibilities(String responsibilities) { this.responsibilities = responsibilities; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getRemoteType() { return remoteType; }
        public void setRemoteType(String remoteType) { this.remoteType = remoteType; }
        public String getEmploymentType() { return employmentType; }
        public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
        public String getExperienceLevel() { return experienceLevel; }
        public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
        public int getMinExperienceYears() { return minExperienceYears; }
        public void setMinExperienceYears(int minExperienceYears) { this.minExperienceYears = minExperienceYears; }
        public Integer getMaxExperienceYears() { return maxExperienceYears; }
        public void setMaxExperienceYears(Integer maxExperienceYears) { this.maxExperienceYears = maxExperienceYears; }
        public String getRequiredEducation() { return requiredEducation; }
        public void setRequiredEducation(String requiredEducation) { this.requiredEducation = requiredEducation; }
        public BigDecimal getSalaryMin() { return salaryMin; }
        public void setSalaryMin(BigDecimal salaryMin) { this.salaryMin = salaryMin; }
        public BigDecimal getSalaryMax() { return salaryMax; }
        public void setSalaryMax(BigDecimal salaryMax) { this.salaryMax = salaryMax; }
        public String getSalaryCurrency() { return salaryCurrency; }
        public void setSalaryCurrency(String salaryCurrency) { this.salaryCurrency = salaryCurrency; }
        public String getApplicationUrl() { return applicationUrl; }
        public void setApplicationUrl(String applicationUrl) { this.applicationUrl = applicationUrl; }
        public String getSourceType() { return sourceType; }
        public void setSourceType(String sourceType) { this.sourceType = sourceType; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public boolean isFeatured() { return featured; }
        public void setFeatured(boolean featured) { this.featured = featured; }
        public List<String> getRequiredSkills() { return requiredSkills; }
        public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }
        public List<String> getPreferredSkills() { return preferredSkills; }
        public void setPreferredSkills(List<String> preferredSkills) { this.preferredSkills = preferredSkills; }
    }

    public static class ReportJobRequest {
        @NotBlank(message = "Reason is required")
        private String reason;
        private String description;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}
