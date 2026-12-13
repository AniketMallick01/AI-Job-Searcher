package com.careerpulse.resume.controller;

import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.resume.dto.ResumeDtos.ExtractedDataDto;
import com.careerpulse.resume.dto.ResumeDtos.ResumeResponse;
import com.careerpulse.resume.service.ResumeService;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
@Tag(name = "Resumes & Parser", description = "Upload PDF/DOCX/DOC resumes, parse structured data, manage versions, and sync to profile")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and automatically parse a PDF, DOCX, or DOC resume")
    public ResponseEntity<ApiResponse<ResumeResponse>> upload(@RequestParam("file") MultipartFile file) {
        ResumeResponse response = resumeService.uploadAndParse(SecurityUtils.getCurrentUserId(), file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume uploaded and parsed successfully", response));
    }

    @GetMapping
    @Operation(summary = "List all resume versions for the current user")
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> listResumes() {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.listUserResumes(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get resume metadata and extracted data by ID")
    public ResponseEntity<ApiResponse<ResumeResponse>> getResume(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getResume(SecurityUtils.getCurrentUserId(), id)));
    }

    @PutMapping("/{id}/extracted")
    @Operation(summary = "Review and update extracted resume data")
    public ResponseEntity<ApiResponse<ResumeResponse>> updateExtracted(@PathVariable Long id, @RequestBody ExtractedDataDto request) {
        return ResponseEntity.ok(ApiResponse.ok("Extracted resume data saved",
                resumeService.updateExtractedData(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @PostMapping("/{id}/apply-to-profile")
    @Operation(summary = "Sync extracted skills and summary to candidate profile")
    public ResponseEntity<ApiResponse<Void>> applyToProfile(@PathVariable Long id) {
        resumeService.applyExtractedToProfile(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Extracted resume fields applied to your profile.", null));
    }

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Set a specific resume version as the active resume")
    public ResponseEntity<ApiResponse<ResumeResponse>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Active resume updated",
                resumeService.activateResume(SecurityUtils.getCurrentUserId(), id)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a resume version")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        resumeService.deleteResume(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Resume version deleted", null));
    }
}
