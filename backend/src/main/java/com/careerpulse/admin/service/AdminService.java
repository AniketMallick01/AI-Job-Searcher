package com.careerpulse.admin.service;

import com.careerpulse.admin.dto.AdminDtos.*;
import com.careerpulse.admin.entity.AdminUser;
import com.careerpulse.admin.entity.AppSetting;
import com.careerpulse.admin.entity.AuditLog;
import com.careerpulse.admin.repository.AdminUserRepository;
import com.careerpulse.admin.repository.AppSettingRepository;
import com.careerpulse.admin.repository.AuditLogRepository;
import com.careerpulse.ai.entity.AiUsageLog;
import com.careerpulse.ai.repository.AiUsageLogRepository;
import com.careerpulse.application.dto.ApplicationDtos.ApplicationResponse;
import com.careerpulse.application.repository.JobApplicationRepository;
import com.careerpulse.application.service.ApplicationService;
import com.careerpulse.ats.repository.AtsReportRepository;
import com.careerpulse.auth.entity.Role;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.dto.PagedResponse;
import com.careerpulse.common.exception.BadRequestException;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.job.entity.Company;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.entity.JobCategory;
import com.careerpulse.job.entity.JobReport;
import com.careerpulse.job.repository.CompanyRepository;
import com.careerpulse.job.repository.JobCategoryRepository;
import com.careerpulse.job.repository.JobReportRepository;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.resume.repository.ResumeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final JobCategoryRepository categoryRepository;
    private final JobApplicationRepository applicationRepository;
    private final JobReportRepository reportRepository;
    private final AtsReportRepository atsReportRepository;
    private final ResumeRepository resumeRepository;
    private final AiUsageLogRepository aiUsageLogRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppSettingRepository settingRepository;
    private final ApplicationService applicationService;

    public AdminService(UserRepository userRepository,
                        AdminUserRepository adminUserRepository,
                        JobRepository jobRepository,
                        CompanyRepository companyRepository,
                        JobCategoryRepository categoryRepository,
                        JobApplicationRepository applicationRepository,
                        JobReportRepository reportRepository,
                        AtsReportRepository atsReportRepository,
                        ResumeRepository resumeRepository,
                        AiUsageLogRepository aiUsageLogRepository,
                        AuditLogRepository auditLogRepository,
                        AppSettingRepository settingRepository,
                        ApplicationService applicationService) {
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.categoryRepository = categoryRepository;
        this.applicationRepository = applicationRepository;
        this.reportRepository = reportRepository;
        this.atsReportRepository = atsReportRepository;
        this.resumeRepository = resumeRepository;
        this.aiUsageLogRepository = aiUsageLogRepository;
        this.auditLogRepository = auditLogRepository;
        this.settingRepository = settingRepository;
        this.applicationService = applicationService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPlatformAnalytics() {
        Map<String, Long> appStatusBreakdown = new LinkedHashMap<>();
        for (String status : List.of("SAVED", "APPLIED", "UNDER_REVIEW", "INTERVIEW_SCHEDULED", "SELECTED", "REJECTED")) {
            appStatusBreakdown.put(status, applicationRepository.countByStatus(status));
        }

        long totalAiCalls = aiUsageLogRepository.count();
        long fallbackCalls = aiUsageLogRepository.countByFallbackUsedTrue();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("activeUsers", userRepository.countByEnabledTrue());
        stats.put("jobSeekersCount", userRepository.countByRole(Role.JOB_SEEKER));
        stats.put("adminsCount", userRepository.countByRole(Role.ADMIN));
        stats.put("totalJobs", jobRepository.count());
        stats.put("activeJobs", jobRepository.countByStatus("ACTIVE"));
        stats.put("flaggedJobs", jobRepository.countByStatus("FLAGGED"));
        stats.put("totalCompanies", companyRepository.count());
        stats.put("totalResumes", resumeRepository.count());
        stats.put("totalAtsReports", atsReportRepository.count());
        stats.put("totalApplications", applicationRepository.count());
        stats.put("openJobReports", reportRepository.countByStatus("OPEN"));
        stats.put("totalAiCalls", totalAiCalls);
        stats.put("aiFallbackCalls", fallbackCalls);
        stats.put("totalAiTokens", aiUsageLogRepository.sumTotalTokens());
        stats.put("applicationBreakdown", appStatusBreakdown);
        return stats;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminUserDto> listUsers(String search, int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), Sort.by(Sort.Direction.DESC, "createdAt"));
        String q = (search == null || search.isBlank()) ? null : search.trim();
        return PagedResponse.from(userRepository.searchUsers(q, pageable).map(this::toUserDto));
    }

    @Transactional
    public AdminUserDto updateUserStatus(Long actorAdminId, Long targetUserId, UpdateUserStatusRequest req) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (actorAdminId.equals(targetUserId) && Boolean.FALSE.equals(req.getEnabled())) {
            throw new BadRequestException("Administrators cannot disable their own account.");
        }
        if (req.getEnabled() != null) user.setEnabled(req.getEnabled());
        if (req.getAccountLocked() != null) user.setAccountLocked(req.getAccountLocked());
        if (req.getRole() != null && !req.getRole().isBlank()) {
            Role nextRole = Role.valueOf(req.getRole().trim().toUpperCase(Locale.ROOT));
            user.setRole(nextRole);
            if (nextRole == Role.ADMIN && adminUserRepository.findByUserId(user.getId()).isEmpty()) {
                AdminUser admin = new AdminUser();
                admin.setUser(user);
                admin.setAssignedBy(actorAdminId);
                adminUserRepository.save(admin);
            }
        }
        user = userRepository.save(user);
        recordAudit(actorAdminId, "ADMIN_UPDATE_USER", "User", String.valueOf(targetUserId));
        return toUserDto(user);
    }

    @Transactional(readOnly = true)
    public List<Company> listCompanies() {
        return companyRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Company saveCompany(Long id, SaveCompanyRequest req) {
        Company company = id != null
                ? companyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Company not found"))
                : new Company();
        company.setName(req.getName().trim());
        company.setIndustry(req.getIndustry());
        company.setWebsite(req.getWebsite());
        company.setHeadquarters(req.getHeadquarters());
        company.setCompanySize(req.getCompanySize());
        company.setDescription(req.getDescription());
        company.setVerified(req.isVerified());
        return companyRepository.save(company);
    }

    @Transactional
    public void deleteCompany(Long id) {
        companyRepository.deleteById(id);
    }

    @Transactional
    public JobCategory createCategory(SaveCategoryRequest req) {
        String slug = req.getName().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        JobCategory cat = categoryRepository.findBySlug(slug).orElseGet(JobCategory::new);
        cat.setName(req.getName().trim());
        cat.setSlug(slug);
        cat.setDescription(req.getDescription());
        return categoryRepository.save(cat);
    }

    @Transactional
    public void deleteCategory(Long id) {
        categoryRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> listAllApplications(int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        return PagedResponse.from(applicationRepository.findAllByOrderByUpdatedAtDesc(pageable)
                .map(applicationService::toApplicationResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobReportDto> listJobReports(int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        return PagedResponse.from(reportRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toReportDto));
    }

    @Transactional
    public JobReportDto resolveJobReport(Long adminId, Long reportId, ResolveReportRequest req) {
        JobReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
        String status = req.getStatus().trim().toUpperCase(Locale.ROOT);
        report.setStatus(status);
        report.setAdminNotes(req.getAdminNotes());
        report.setResolvedByUserId(adminId);
        report.setResolvedAt(LocalDateTime.now());
        if ("RESOLVED_REMOVED".equals(status)) {
            Job job = report.getJob();
            job.setStatus("FLAGGED");
            jobRepository.save(job);
        }
        report = reportRepository.save(report);
        recordAudit(adminId, "ADMIN_RESOLVE_REPORT", "JobReport", String.valueOf(reportId));
        return toReportDto(report);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AiUsageLog> listAiUsage(int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        return PagedResponse.from(aiUsageLogRepository.findAllByOrderByCreatedAtDesc(pageable));
    }

    @Transactional(readOnly = true)
    public List<AppSetting> listSettings() {
        return settingRepository.findAll();
    }

    @Transactional
    public AppSetting updateSetting(Long adminId, UpdateSettingRequest req) {
        AppSetting setting = settingRepository.findById(req.getSettingKey()).orElseGet(AppSetting::new);
        setting.setSettingKey(req.getSettingKey().trim());
        setting.setSettingValue(req.getSettingValue().trim());
        if (req.getDescription() != null) setting.setDescription(req.getDescription());
        setting.setUpdatedByUserId(adminId);
        setting = settingRepository.save(setting);
        recordAudit(adminId, "ADMIN_UPDATE_SETTING", "AppSetting", setting.getSettingKey());
        return setting;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLog> listAuditLogs(int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        return PagedResponse.from(auditLogRepository.findAllByOrderByCreatedAtDesc(pageable));
    }

    private void recordAudit(Long actorId, String action, String entityType, String entityId) {
        AuditLog log = new AuditLog();
        log.setUser(userRepository.findById(actorId).orElse(null));
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        auditLogRepository.save(log);
    }

    private AdminUserDto toUserDto(User u) {
        return new AdminUserDto(
                u.getId(), u.getFullName(), u.getEmail(), u.getRole().name(),
                u.isEmailVerified(), u.isEnabled(), u.isAccountLocked(),
                u.getLastLoginAt(), u.getCreatedAt()
        );
    }

    private JobReportDto toReportDto(JobReport r) {
        return new JobReportDto(
                r.getId(),
                r.getJob().getId(),
                r.getJob().getTitle(),
                r.getJob().getCompany().getName(),
                r.getReportedBy() != null ? r.getReportedBy().getEmail() : "Anonymous",
                r.getReason(),
                r.getDescription(),
                r.getStatus(),
                r.getAdminNotes(),
                r.getCreatedAt(),
                r.getResolvedAt()
        );
    }
}
