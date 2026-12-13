package com.careerpulse.admin.controller;

import com.careerpulse.admin.dto.AdminDtos.*;
import com.careerpulse.admin.entity.AppSetting;
import com.careerpulse.admin.entity.AuditLog;
import com.careerpulse.admin.service.AdminService;
import com.careerpulse.ai.entity.AiUsageLog;
import com.careerpulse.application.dto.ApplicationDtos.ApplicationResponse;
import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.common.dto.PagedResponse;
import com.careerpulse.job.dto.JobDtos.JobResponse;
import com.careerpulse.job.dto.JobDtos.SaveJobRequest;
import com.careerpulse.job.entity.Company;
import com.careerpulse.job.entity.JobCategory;
import com.careerpulse.job.service.ExternalJobSyncService;
import com.careerpulse.job.service.JobService;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Console", description = "Platform governance, analytics, job & company CRUD, moderation, and AI usage monitoring")
public class AdminController {

    private final AdminService adminService;
    private final JobService jobService;
    private final ExternalJobSyncService externalJobSyncService;

    public AdminController(AdminService adminService,
                           JobService jobService,
                           ExternalJobSyncService externalJobSyncService) {
        this.adminService = adminService;
        this.jobService = jobService;
        this.externalJobSyncService = externalJobSyncService;
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get platform-wide analytics and KPIs")
    public ResponseEntity<ApiResponse<Map<String, Object>>> analytics() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getPlatformAnalytics()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PagedResponse<AdminUserDto>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(search, page, size)));
    }

    @PatchMapping("/users/{id}")
    public ResponseEntity<ApiResponse<AdminUserDto>> updateUser(@PathVariable Long id,
                                                                @RequestBody UpdateUserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User updated",
                adminService.updateUserStatus(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<PagedResponse<JobResponse>>> listJobs(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                jobService.searchJobs(q, null, null, null, null, null, null, null, "newest", page, size, true)));
    }

    @PostMapping("/jobs")
    public ResponseEntity<ApiResponse<JobResponse>> createJob(@Valid @RequestBody SaveJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job created", jobService.createOrUpdateJob(null, SecurityUtils.getCurrentUserId(), request)));
    }

    @PutMapping("/jobs/{id}")
    public ResponseEntity<ApiResponse<JobResponse>> updateJob(@PathVariable Long id, @Valid @RequestBody SaveJobRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Job updated",
                jobService.createOrUpdateJob(id, SecurityUtils.getCurrentUserId(), request)));
    }

    @DeleteMapping("/jobs/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.ok(ApiResponse.ok("Job deleted", null));
    }

    @PostMapping("/jobs/sync-external")
    @Operation(summary = "Sync verified external job feed into the job catalog")
    public ResponseEntity<ApiResponse<Map<String, Object>>> syncExternalJobs(@RequestParam(defaultValue = "15") int limit) {
        return ResponseEntity.ok(ApiResponse.ok("External job sync executed", externalJobSyncService.syncExternalJobs(limit)));
    }

    @GetMapping("/companies")
    public ResponseEntity<ApiResponse<List<Company>>> listCompanies() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listCompanies()));
    }

    @PostMapping("/companies")
    public ResponseEntity<ApiResponse<Company>> createCompany(@Valid @RequestBody SaveCompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Company created", adminService.saveCompany(null, request)));
    }

    @PutMapping("/companies/{id}")
    public ResponseEntity<ApiResponse<Company>> updateCompany(@PathVariable Long id, @Valid @RequestBody SaveCompanyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company updated", adminService.saveCompany(id, request)));
    }

    @DeleteMapping("/companies/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCompany(@PathVariable Long id) {
        adminService.deleteCompany(id);
        return ResponseEntity.ok(ApiResponse.ok("Company deleted", null));
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<JobCategory>> createCategory(@Valid @RequestBody SaveCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Category saved", adminService.createCategory(request)));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        adminService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.ok("Category deleted", null));
    }

    @GetMapping("/applications")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationResponse>>> listApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAllApplications(page, size)));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<PagedResponse<JobReportDto>>> listReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listJobReports(page, size)));
    }

    @PatchMapping("/reports/{id}")
    public ResponseEntity<ApiResponse<JobReportDto>> resolveReport(@PathVariable Long id,
                                                                   @Valid @RequestBody ResolveReportRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Report updated",
                adminService.resolveJobReport(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @GetMapping("/ai-usage")
    public ResponseEntity<ApiResponse<PagedResponse<AiUsageLog>>> listAiUsage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAiUsage(page, size)));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<List<AppSetting>>> listSettings() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listSettings()));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<AppSetting>> updateSetting(@Valid @RequestBody UpdateSettingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Setting saved",
                adminService.updateSetting(SecurityUtils.getCurrentUserId(), request)));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLog>>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAuditLogs(page, size)));
    }
}
