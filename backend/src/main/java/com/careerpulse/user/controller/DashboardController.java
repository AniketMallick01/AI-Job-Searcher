package com.careerpulse.user.controller;

import com.careerpulse.application.dto.ApplicationDtos.ApplicationResponse;
import com.careerpulse.application.repository.JobApplicationRepository;
import com.careerpulse.application.repository.SavedJobRepository;
import com.careerpulse.application.service.ApplicationService;
import com.careerpulse.ats.dto.AtsDtos.AtsReportResponse;
import com.careerpulse.ats.service.AtsService;
import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.job.dto.JobDtos.JobResponse;
import com.careerpulse.job.service.JobService;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.recommendation.dto.RecommendationDtos.RecommendationResponse;
import com.careerpulse.recommendation.service.RecommendationService;
import com.careerpulse.security.SecurityUtils;
import com.careerpulse.user.dto.ProfileDtos.FullProfileResponse;
import com.careerpulse.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "User Dashboard", description = "Aggregated career intelligence metrics, charts, and recommendations")
public class DashboardController {

    private final UserProfileService profileService;
    private final RecommendationService recommendationService;
    private final SavedJobRepository savedJobRepository;
    private final JobApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final AtsService atsService;
    private final JobService jobService;
    private final NotificationService notificationService;

    public DashboardController(UserProfileService profileService,
                               RecommendationService recommendationService,
                               SavedJobRepository savedJobRepository,
                               JobApplicationRepository applicationRepository,
                               ApplicationService applicationService,
                               AtsService atsService,
                               JobService jobService,
                               NotificationService notificationService) {
        this.profileService = profileService;
        this.recommendationService = recommendationService;
        this.savedJobRepository = savedJobRepository;
        this.applicationRepository = applicationRepository;
        this.applicationService = applicationService;
        this.atsService = atsService;
        this.jobService = jobService;
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Get aggregated dashboard analytics for the logged-in job seeker")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        Long userId = SecurityUtils.getCurrentUserId();

        FullProfileResponse profile = profileService.getFullProfile(userId);
        List<RecommendationResponse> recs = recommendationService.generateAndGetRecommendations(
                userId, false, null, null, null, null, null, null);
        List<ApplicationResponse> applications = applicationService.listApplications(userId, null);
        List<AtsReportResponse> atsReports = atsService.listUserReports(userId);
        List<JobResponse> latestJobs = jobService.searchJobs(
                null, null, null, null, null, null, null, null, "newest", 0, 5, false).getContent();

        long highMatches = recs.stream().filter(r -> r.compatibilityScore() >= 75).count();
        long savedCount = savedJobRepository.countByUserId(userId);
        long appliedCount = applications.stream().filter(a -> !"SAVED".equals(a.status())).count();
        long interviewCount = applications.stream()
                .filter(a -> "INTERVIEW_SCHEDULED".equals(a.status())
                        || (a.interviewAt() != null && a.interviewAt().isAfter(LocalDateTime.now())))
                .count();

        Map<String, Long> pipelineCounts = new LinkedHashMap<>();
        for (String status : List.of("SAVED", "APPLIED", "UNDER_REVIEW", "INTERVIEW_SCHEDULED", "SELECTED", "REJECTED")) {
            pipelineCounts.put(status, applications.stream().filter(a -> status.equals(a.status())).count());
        }

        Map<String, Long> skillGaps = new LinkedHashMap<>();
        for (RecommendationResponse rec : recs) {
            for (String missing : rec.missingSkills()) {
                skillGaps.merge(missing, 1L, Long::sum);
            }
        }
        List<Map<String, Object>> topSkillGaps = skillGaps.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(6)
                .map(e -> Map.<String, Object>of("skill", e.getKey(), "demandCount", e.getValue()))
                .toList();

        Integer latestAtsScore = atsReports.isEmpty() ? null : atsReports.get(0).overallScore();
        List<Map<String, Object>> atsTrend = atsReports.stream().limit(8)
                .map(r -> Map.<String, Object>of(
                        "id", r.id(),
                        "title", r.targetJobTitle() == null ? "Role" : r.targetJobTitle(),
                        "score", r.overallScore(),
                        "date", r.createdAt().toLocalDate().toString()
                )).toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("profileCompletionPct", profile.profileCompletionPct());
        payload.put("missingProfileSections", profile.missingProfileSections());
        payload.put("totalRecommendedJobs", recs.size());
        payload.put("highMatchJobsCount", highMatches);
        payload.put("savedJobsCount", savedCount);
        payload.put("appliedJobsCount", appliedCount);
        payload.put("upcomingInterviewsCount", interviewCount);
        payload.put("latestAtsScore", latestAtsScore);
        payload.put("unreadNotificationsCount", notificationService.getUnreadCount(userId));
        payload.put("pipelineCounts", pipelineCounts);
        payload.put("topSkillGaps", topSkillGaps);
        payload.put("atsTrend", atsTrend);
        payload.put("topRecommendations", recs.stream().limit(4).toList());
        payload.put("latestJobs", latestJobs);
        payload.put("upcomingInterviews", applications.stream()
                .filter(a -> "INTERVIEW_SCHEDULED".equals(a.status()) || a.interviewAt() != null)
                .limit(4)
                .toList());

        return ResponseEntity.ok(ApiResponse.ok(payload));
    }
}
