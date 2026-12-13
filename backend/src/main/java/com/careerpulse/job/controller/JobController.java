package com.careerpulse.job.controller;

import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.common.dto.PagedResponse;
import com.careerpulse.job.dto.JobDtos.JobResponse;
import com.careerpulse.job.dto.JobDtos.ReportJobRequest;
import com.careerpulse.job.service.JobService;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Jobs", description = "Search, filter, inspect, and report job opportunities")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    @Operation(summary = "Search and filter active job listings")
    public ResponseEntity<ApiResponse<PagedResponse<JobResponse>>> searchJobs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String remoteType,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) String experienceLevel,
            @RequestParam(required = false) BigDecimal minSalary,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sourceType,
            @RequestParam(defaultValue = "newest") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                jobService.searchJobs(q, location, remoteType, employmentType, experienceLevel,
                        minSalary, categoryId, sourceType, sortBy, page, size, false)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get job details by ID")
    public ResponseEntity<ApiResponse<JobResponse>> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJob(id)));
    }

    @PostMapping("/{id}/report")
    @Operation(summary = "Report a suspicious, expired, or fraudulent job listing")
    public ResponseEntity<ApiResponse<Void>> reportJob(@PathVariable Long id,
                                                       @Valid @RequestBody ReportJobRequest request) {
        jobService.reportJob(id, SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Report submitted for administrator review.", null));
    }
}
