package com.careerpulse.admin.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public class AdminDtos {

    public record AdminUserDto(
            Long id,
            String fullName,
            String email,
            String role,
            boolean emailVerified,
            boolean enabled,
            boolean accountLocked,
            LocalDateTime lastLoginAt,
            LocalDateTime createdAt
    ) {}

    public static class UpdateUserStatusRequest {
        private Boolean enabled;
        private Boolean accountLocked;
        private String role;
        public Boolean getEnabled() { return enabled; }
        public void setEnabled(Boolean enabled) { this.enabled = enabled; }
        public Boolean getAccountLocked() { return accountLocked; }
        public void setAccountLocked(Boolean accountLocked) { this.accountLocked = accountLocked; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    public static class SaveCompanyRequest {
        @NotBlank(message = "Company name is required")
        private String name;
        private String industry;
        private String website;
        private String headquarters;
        private String companySize;
        private String description;
        private boolean verified;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getIndustry() { return industry; }
        public void setIndustry(String industry) { this.industry = industry; }
        public String getWebsite() { return website; }
        public void setWebsite(String website) { this.website = website; }
        public String getHeadquarters() { return headquarters; }
        public void setHeadquarters(String headquarters) { this.headquarters = headquarters; }
        public String getCompanySize() { return companySize; }
        public void setCompanySize(String companySize) { this.companySize = companySize; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public boolean isVerified() { return verified; }
        public void setVerified(boolean verified) { this.verified = verified; }
    }

    public static class SaveCategoryRequest {
        @NotBlank(message = "Category name is required")
        private String name;
        private String description;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ResolveReportRequest {
        @NotBlank(message = "Resolution status is required")
        private String status; // UNDER_REVIEW, RESOLVED_REMOVED, DISMISSED
        private String adminNotes;
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getAdminNotes() { return adminNotes; }
        public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }
    }

    public static class UpdateSettingRequest {
        @NotBlank
        private String settingKey;
        @NotBlank
        private String settingValue;
        private String description;
        public String getSettingKey() { return settingKey; }
        public void setSettingKey(String settingKey) { this.settingKey = settingKey; }
        public String getSettingValue() { return settingValue; }
        public void setSettingValue(String settingValue) { this.settingValue = settingValue; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public record JobReportDto(
            Long id,
            Long jobId,
            String jobTitle,
            String companyName,
            String reportedByEmail,
            String reason,
            String description,
            String status,
            String adminNotes,
            LocalDateTime createdAt,
            LocalDateTime resolvedAt
    ) {}
}
