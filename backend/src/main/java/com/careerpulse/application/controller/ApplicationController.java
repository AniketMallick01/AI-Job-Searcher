package com.careerpulse.application.controller;

import com.careerpulse.application.dto.ApplicationDtos.*;
import com.careerpulse.application.service.ApplicationService;
import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Saved Jobs & Applications", description = "Bookmark jobs, track application lifecycle, notes, interviews, and reminders")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/saved-jobs")
    @Operation(summary = "List user's saved favorite jobs")
    public ResponseEntity<ApiResponse<List<SavedJobResponse>>> listSaved() {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.listSavedJobs(SecurityUtils.getCurrentUserId())));
    }

    @PostMapping("/saved-jobs")
    @Operation(summary = "Save a job to favorites")
    public ResponseEntity<ApiResponse<SavedJobResponse>> saveJob(@Valid @RequestBody SaveJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job saved", applicationService.saveJob(SecurityUtils.getCurrentUserId(), request)));
    }

    @DeleteMapping("/saved-jobs/{jobId}")
    @Operation(summary = "Remove a job from favorites")
    public ResponseEntity<ApiResponse<Void>> unsaveJob(@PathVariable Long jobId) {
        applicationService.unsaveJob(SecurityUtils.getCurrentUserId(), jobId);
        return ResponseEntity.ok(ApiResponse.ok("Job removed from saved list", null));
    }

    @GetMapping("/applications")
    @Operation(summary = "List user's job applications with optional status filter")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> listApplications(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.listApplications(SecurityUtils.getCurrentUserId(), status)));
    }

    @PostMapping("/applications")
    @Operation(summary = "Track a new job application")
    public ResponseEntity<ApiResponse<ApplicationResponse>> apply(@Valid @RequestBody ApplyJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application recorded",
                        applicationService.createOrUpdateApplication(SecurityUtils.getCurrentUserId(), request)));
    }

    @PatchMapping("/applications/{id}")
    @Operation(summary = "Update application status, notes, interview date, or reminder")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateApplication(
            @PathVariable Long id,
            @RequestBody UpdateApplicationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Application updated",
                applicationService.updateApplication(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @DeleteMapping("/applications/{id}")
    @Operation(summary = "Delete an application record")
    public ResponseEntity<ApiResponse<Void>> deleteApplication(@PathVariable Long id) {
        applicationService.deleteApplication(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Application deleted", null));
    }
}
