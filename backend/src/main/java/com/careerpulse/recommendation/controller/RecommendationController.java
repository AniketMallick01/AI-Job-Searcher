package com.careerpulse.recommendation.controller;

import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.recommendation.dto.RecommendationDtos.RecommendationResponse;
import com.careerpulse.recommendation.service.RecommendationService;
import com.careerpulse.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@Tag(name = "AI Job Recommendations", description = "Multi-factor job matching scores, explanations, and skill gap analysis")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    @Operation(summary = "Get personalized job recommendations with compatibility scores and explanations")
    public ResponseEntity<ApiResponse<List<RecommendationResponse>>> getRecommendations(
            @RequestParam(defaultValue = "false") boolean refresh,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) BigDecimal minSalary,
            @RequestParam(required = false) String experienceLevel,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) Integer minScore) {
        List<RecommendationResponse> data = recommendationService.generateAndGetRecommendations(
                SecurityUtils.getCurrentUserId(), refresh, location, minSalary, experienceLevel,
                company, employmentType, minScore);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @PostMapping("/recalculate")
    @Operation(summary = "Force recalculation of job recommendations for current candidate")
    public ResponseEntity<ApiResponse<List<RecommendationResponse>>> recalculate() {
        List<RecommendationResponse> data = recommendationService.generateAndGetRecommendations(
                SecurityUtils.getCurrentUserId(), true, null, null, null, null, null, null);
        return ResponseEntity.ok(ApiResponse.ok("Recommendations recalculated", data));
    }
}
