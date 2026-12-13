package com.careerpulse.ai.controller;

import com.careerpulse.ai.dto.AiDtos.ImproveResumeRequest;
import com.careerpulse.ai.dto.AiDtos.ImproveResumeResponse;
import com.careerpulse.ai.service.AiOrchestrationService;
import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
@Tag(name = "AI Resume Assistant", description = "Grounded resume rewriting, achievement bullet generation, keyword optimization, and grammar audit")
public class ResumeAssistantController {

    private final AiOrchestrationService aiService;

    public ResumeAssistantController(AiOrchestrationService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/status")
    @Operation(summary = "Check whether external LLM API is configured or heuristic NLP mode is active")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus() {
        boolean configured = aiService.isExternalAiActive();
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "externalLlmConfigured", configured,
                "activeMode", configured ? "OPENAI_COMPATIBLE_LLM" : "BUILT_IN_NLP_ENGINE"
        )));
    }

    @PostMapping("/improve")
    @Operation(summary = "Generate grounded resume improvements for review and approval")
    public ResponseEntity<ApiResponse<ImproveResumeResponse>> improve(@Valid @RequestBody ImproveResumeRequest request) {
        ImproveResumeResponse result = aiService.improveResume(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Suggestions generated for review", result));
    }
}
