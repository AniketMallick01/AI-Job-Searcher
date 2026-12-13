package com.careerpulse.ats.controller;

import com.careerpulse.ats.dto.AtsDtos.AnalyzeAtsRequest;
import com.careerpulse.ats.dto.AtsDtos.AtsReportResponse;
import com.careerpulse.ats.service.AtsPdfExportService;
import com.careerpulse.ats.service.AtsService;
import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/ats")
@Tag(name = "ATS Resume Checker", description = "Analyze resume against target job description and export PDF ATS reports")
public class AtsController {

    private final AtsService atsService;
    private final AtsPdfExportService pdfExportService;

    public AtsController(AtsService atsService, AtsPdfExportService pdfExportService) {
        this.atsService = atsService;
        this.pdfExportService = pdfExportService;
    }

    @PostMapping("/analyze")
    @Operation(summary = "Analyze an existing or active resume against a target job description")
    public ResponseEntity<ApiResponse<AtsReportResponse>> analyze(@Valid @RequestBody AnalyzeAtsRequest request) {
        AtsReportResponse response = atsService.analyze(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("ATS analysis completed", response));
    }

    @PostMapping(value = "/analyze-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a resume and run ATS compatibility analysis in one step")
    public ResponseEntity<ApiResponse<AtsReportResponse>> analyzeUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "targetJobTitle", required = false) String targetJobTitle,
            @RequestParam("jobDescriptionText") String jobDescriptionText) {
        AtsReportResponse response = atsService.analyzeWithUploadedResume(
                SecurityUtils.getCurrentUserId(), file, targetJobTitle, jobDescriptionText);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("ATS analysis completed", response));
    }

    @GetMapping("/reports")
    @Operation(summary = "List user ATS report history")
    public ResponseEntity<ApiResponse<List<AtsReportResponse>>> listReports() {
        return ResponseEntity.ok(ApiResponse.ok(atsService.listUserReports(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/reports/{id}")
    @Operation(summary = "Get a specific ATS report")
    public ResponseEntity<ApiResponse<AtsReportResponse>> getReport(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(atsService.getReport(SecurityUtils.getCurrentUserId(), id)));
    }

    @GetMapping(value = "/reports/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download ATS analysis report as a PDF")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        AtsReportResponse report = atsService.getReport(SecurityUtils.getCurrentUserId(), id);
        byte[] pdf = pdfExportService.generatePdf(report);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=ats-report-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
