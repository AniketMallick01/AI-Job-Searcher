package com.careerpulse.user.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ProfileDtos {

    public record FullProfileResponse(
            Long userId,
            String fullName,
            String email,
            String role,
            boolean emailVerified,
            String phone,
            String location,
            String headline,
            String summary,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String currentTitle,
            BigDecimal yearsOfExperience,
            int profileCompletionPct,
            List<String> missingProfileSections,
            PreferenceDto preferences,
            List<SkillDto> skills,
            List<EducationDto> education,
            List<ExperienceDto> workExperience,
            List<ProjectDto> projects,
            List<CertificationDto> certifications
    ) {}

    public static class UpdateProfileRequest {
        @NotBlank(message = "Full name is required")
        @Size(max = 150)
        private String fullName;
        @Size(max = 40)
        private String phone;
        @Size(max = 150)
        private String location;
        @Size(max = 200)
        private String headline;
        @Size(max = 4000)
        private String summary;
        @Size(max = 255)
        private String linkedinUrl;
        @Size(max = 255)
        private String githubUrl;
        @Size(max = 255)
        private String portfolioUrl;
        @Size(max = 150)
        private String currentTitle;
        @DecimalMin("0.0")
        @DecimalMax("60.0")
        private BigDecimal yearsOfExperience;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getHeadline() { return headline; }
        public void setHeadline(String headline) { this.headline = headline; }
        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }
        public String getLinkedinUrl() { return linkedinUrl; }
        public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
        public String getGithubUrl() { return githubUrl; }
        public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
        public String getPortfolioUrl() { return portfolioUrl; }
        public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
        public String getCurrentTitle() { return currentTitle; }
        public void setCurrentTitle(String currentTitle) { this.currentTitle = currentTitle; }
        public BigDecimal getYearsOfExperience() { return yearsOfExperience; }
        public void setYearsOfExperience(BigDecimal yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
    }

    public static class PreferenceDto {
        private List<String> preferredRoles;
        private List<String> preferredIndustries;
        private List<String> preferredLocations;
        private List<String> employmentTypes;
        private BigDecimal expectedSalaryMin;
        private BigDecimal expectedSalaryMax;
        private String salaryCurrency = "USD";
        private String remotePreference = "ANY";
        private boolean emailNotificationsEnabled = true;
        private String jobAlertFrequency = "DAILY";

        public List<String> getPreferredRoles() { return preferredRoles; }
        public void setPreferredRoles(List<String> preferredRoles) { this.preferredRoles = preferredRoles; }
        public List<String> getPreferredIndustries() { return preferredIndustries; }
        public void setPreferredIndustries(List<String> preferredIndustries) { this.preferredIndustries = preferredIndustries; }
        public List<String> getPreferredLocations() { return preferredLocations; }
        public void setPreferredLocations(List<String> preferredLocations) { this.preferredLocations = preferredLocations; }
        public List<String> getEmploymentTypes() { return employmentTypes; }
        public void setEmploymentTypes(List<String> employmentTypes) { this.employmentTypes = employmentTypes; }
        public BigDecimal getExpectedSalaryMin() { return expectedSalaryMin; }
        public void setExpectedSalaryMin(BigDecimal expectedSalaryMin) { this.expectedSalaryMin = expectedSalaryMin; }
        public BigDecimal getExpectedSalaryMax() { return expectedSalaryMax; }
        public void setExpectedSalaryMax(BigDecimal expectedSalaryMax) { this.expectedSalaryMax = expectedSalaryMax; }
        public String getSalaryCurrency() { return salaryCurrency; }
        public void setSalaryCurrency(String salaryCurrency) { this.salaryCurrency = salaryCurrency; }
        public String getRemotePreference() { return remotePreference; }
        public void setRemotePreference(String remotePreference) { this.remotePreference = remotePreference; }
        public boolean isEmailNotificationsEnabled() { return emailNotificationsEnabled; }
        public void setEmailNotificationsEnabled(boolean emailNotificationsEnabled) { this.emailNotificationsEnabled = emailNotificationsEnabled; }
        public String getJobAlertFrequency() { return jobAlertFrequency; }
        public void setJobAlertFrequency(String jobAlertFrequency) { this.jobAlertFrequency = jobAlertFrequency; }
    }

    public static class SkillDto {
        private Long id;
        private Long skillId;
        @NotBlank(message = "Skill name is required")
        private String name;
        private String category;
        private boolean softSkill;
        private String proficiencyLevel = "INTERMEDIATE";
        private BigDecimal yearsUsed;
        private String source;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getSkillId() { return skillId; }
        public void setSkillId(Long skillId) { this.skillId = skillId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public boolean isSoftSkill() { return softSkill; }
        public void setSoftSkill(boolean softSkill) { this.softSkill = softSkill; }
        public String getProficiencyLevel() { return proficiencyLevel; }
        public void setProficiencyLevel(String proficiencyLevel) { this.proficiencyLevel = proficiencyLevel; }
        public BigDecimal getYearsUsed() { return yearsUsed; }
        public void setYearsUsed(BigDecimal yearsUsed) { this.yearsUsed = yearsUsed; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
    }

    public static class EducationDto {
        private Long id;
        @NotBlank(message = "Institution is required")
        private String institution;
        @NotBlank(message = "Degree is required")
        private String degree;
        private String fieldOfStudy;
        private LocalDate startDate;
        private LocalDate endDate;
        private boolean current;
        private String gradeOrGpa;
        private String description;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getInstitution() { return institution; }
        public void setInstitution(String institution) { this.institution = institution; }
        public String getDegree() { return degree; }
        public void setDegree(String degree) { this.degree = degree; }
        public String getFieldOfStudy() { return fieldOfStudy; }
        public void setFieldOfStudy(String fieldOfStudy) { this.fieldOfStudy = fieldOfStudy; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public boolean isCurrent() { return current; }
        public void setCurrent(boolean current) { this.current = current; }
        public String getGradeOrGpa() { return gradeOrGpa; }
        public void setGradeOrGpa(String gradeOrGpa) { this.gradeOrGpa = gradeOrGpa; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ExperienceDto {
        private Long id;
        @NotBlank(message = "Company name is required")
        private String companyName;
        @NotBlank(message = "Job title is required")
        private String jobTitle;
        private String location;
        private String employmentType;
        private LocalDate startDate;
        private LocalDate endDate;
        private boolean current;
        private String description;
        private String achievements;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCompanyName() { return companyName; }
        public void setCompanyName(String companyName) { this.companyName = companyName; }
        public String getJobTitle() { return jobTitle; }
        public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getEmploymentType() { return employmentType; }
        public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public boolean isCurrent() { return current; }
        public void setCurrent(boolean current) { this.current = current; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getAchievements() { return achievements; }
        public void setAchievements(String achievements) { this.achievements = achievements; }
    }

    public static class ProjectDto {
        private Long id;
        @NotBlank(message = "Project title is required")
        private String title;
        private String role;
        private String techStack;
        private String projectUrl;
        private LocalDate startDate;
        private LocalDate endDate;
        private String description;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getTechStack() { return techStack; }
        public void setTechStack(String techStack) { this.techStack = techStack; }
        public String getProjectUrl() { return projectUrl; }
        public void setProjectUrl(String projectUrl) { this.projectUrl = projectUrl; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class CertificationDto {
        private Long id;
        @NotBlank(message = "Certification name is required")
        private String name;
        @NotBlank(message = "Issuing organization is required")
        private String issuingOrganization;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private String credentialId;
        private String credentialUrl;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getIssuingOrganization() { return issuingOrganization; }
        public void setIssuingOrganization(String issuingOrganization) { this.issuingOrganization = issuingOrganization; }
        public LocalDate getIssueDate() { return issueDate; }
        public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
        public String getCredentialId() { return credentialId; }
        public void setCredentialId(String credentialId) { this.credentialId = credentialId; }
        public String getCredentialUrl() { return credentialUrl; }
        public void setCredentialUrl(String credentialUrl) { this.credentialUrl = credentialUrl; }
    }
}
