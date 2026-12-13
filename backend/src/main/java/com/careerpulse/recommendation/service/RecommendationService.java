package com.careerpulse.recommendation.service;

import com.careerpulse.ai.service.AiOrchestrationService;
import com.careerpulse.ai.service.NlpHeuristicEngine;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.entity.JobSkill;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.job.service.JobService;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.recommendation.dto.RecommendationDtos.RecommendationResponse;
import com.careerpulse.recommendation.entity.JobRecommendation;
import com.careerpulse.recommendation.repository.JobRecommendationRepository;
import com.careerpulse.resume.entity.Resume;
import com.careerpulse.resume.entity.ResumeExtractedData;
import com.careerpulse.resume.repository.ResumeExtractedDataRepository;
import com.careerpulse.resume.repository.ResumeRepository;
import com.careerpulse.user.entity.*;
import com.careerpulse.user.repository.*;
import com.careerpulse.user.service.UserProfileService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class RecommendationService {

    private final JobRecommendationRepository recommendationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final UserSkillRepository userSkillRepository;
    private final EducationRepository educationRepository;
    private final WorkExperienceRepository experienceRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeExtractedDataRepository extractedDataRepository;
    private final UserProfileService profileService;
    private final JobService jobService;
    private final NlpHeuristicEngine nlpEngine;
    private final AiOrchestrationService aiService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public RecommendationService(JobRecommendationRepository recommendationRepository,
                                 JobRepository jobRepository,
                                 UserRepository userRepository,
                                 UserProfileRepository profileRepository,
                                 UserPreferenceRepository preferenceRepository,
                                 UserSkillRepository userSkillRepository,
                                 EducationRepository educationRepository,
                                 WorkExperienceRepository experienceRepository,
                                 ResumeRepository resumeRepository,
                                 ResumeExtractedDataRepository extractedDataRepository,
                                 UserProfileService profileService,
                                 JobService jobService,
                                 NlpHeuristicEngine nlpEngine,
                                 AiOrchestrationService aiService,
                                 NotificationService notificationService,
                                 ObjectMapper objectMapper) {
        this.recommendationRepository = recommendationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.preferenceRepository = preferenceRepository;
        this.userSkillRepository = userSkillRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.resumeRepository = resumeRepository;
        this.extractedDataRepository = extractedDataRepository;
        this.profileService = profileService;
        this.jobService = jobService;
        this.nlpEngine = nlpEngine;
        this.aiService = aiService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<RecommendationResponse> generateAndGetRecommendations(
            Long userId, boolean forceRefresh,
            String locationFilter, BigDecimal minSalaryFilter,
            String experienceFilter, String companyFilter,
            String employmentTypeFilter, Integer minScoreFilter) {

        long start = System.currentTimeMillis();
        List<JobRecommendation> existing = recommendationRepository.findByUserIdOrderByCompatibilityScoreDesc(userId);
        if (forceRefresh || existing.isEmpty()) {
            existing = recalculateForUser(userId);
            aiService.recordNonLlmUsage(userId, "JOB_RECOMMENDATION", System.currentTimeMillis() - start);
        }

        return existing.stream()
                .filter(r -> "ACTIVE".equals(r.getJob().getStatus()))
                .filter(r -> locationFilter == null || locationFilter.isBlank()
                        || r.getJob().getLocation().toLowerCase(Locale.ROOT).contains(locationFilter.trim().toLowerCase(Locale.ROOT))
                        || r.getJob().getRemoteType().equalsIgnoreCase(locationFilter.trim()))
                .filter(r -> minSalaryFilter == null
                        || (r.getJob().getSalaryMax() != null && r.getJob().getSalaryMax().compareTo(minSalaryFilter) >= 0)
                        || (r.getJob().getSalaryMin() != null && r.getJob().getSalaryMin().compareTo(minSalaryFilter) >= 0))
                .filter(r -> experienceFilter == null || experienceFilter.isBlank()
                        || r.getJob().getExperienceLevel().equalsIgnoreCase(experienceFilter.trim()))
                .filter(r -> companyFilter == null || companyFilter.isBlank()
                        || r.getJob().getCompany().getName().toLowerCase(Locale.ROOT).contains(companyFilter.trim().toLowerCase(Locale.ROOT)))
                .filter(r -> employmentTypeFilter == null || employmentTypeFilter.isBlank()
                        || r.getJob().getEmploymentType().equalsIgnoreCase(employmentTypeFilter.trim()))
                .filter(r -> minScoreFilter == null || r.getCompatibilityScore() >= minScoreFilter)
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<JobRecommendation> recalculateForUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        UserPreference pref = preferenceRepository.findByUserId(userId).orElse(null);
        Resume activeResume = resumeRepository.findFirstByUserIdAndActiveTrue(userId).orElse(null);
        ResumeExtractedData extracted = activeResume != null
                ? extractedDataRepository.findByResumeId(activeResume.getId()).orElse(null)
                : null;

        Set<String> candidateSkills = collectCandidateSkills(userId, activeResume, extracted);
        double candidateYears = resolveCandidateYears(profile, experienceRepository.findByUserIdOrderByStartDateDesc(userId));
        List<Education> educationList = educationRepository.findByUserIdOrderByStartDateDesc(userId);
        List<String> preferredRoles = pref != null ? profileService.readList(pref.getPreferredRoles()) : List.of();
        List<String> preferredLocations = pref != null ? profileService.readList(pref.getPreferredLocations()) : List.of();
        List<String> preferredTypes = pref != null ? profileService.readList(pref.getEmploymentTypes()) : List.of();
        String resumeText = activeResume != null && activeResume.getRawText() != null ? activeResume.getRawText() : "";

        List<Job> activeJobs = jobRepository.findByStatusOrderByPostedAtDesc("ACTIVE");
        List<JobRecommendation> saved = new ArrayList<>();
        int highMatchCount = 0;

        for (Job job : activeJobs) {
            ScoreBreakdown score = evaluateJob(job, candidateSkills, candidateYears, educationList,
                    profile, pref, preferredRoles, preferredLocations, preferredTypes, resumeText);

            JobRecommendation rec = recommendationRepository.findByUserIdAndJobId(userId, job.getId())
                    .orElseGet(JobRecommendation::new);
            rec.setUser(user);
            rec.setJob(job);
            rec.setResume(activeResume);
            rec.setCompatibilityScore(score.overall);
            rec.setSkillsScore(score.skills);
            rec.setExperienceScore(score.experience);
            rec.setEducationScore(score.education);
            rec.setPreferenceScore(score.preference);
            rec.setMatchedSkillsJson(writeList(score.matchedSkills));
            rec.setMissingSkillsJson(writeList(score.missingSkills));
            rec.setExplanation(score.explanation);
            rec.setImprovementTips(score.improvementTips);

            saved.add(recommendationRepository.save(rec));
            if (score.overall >= 80) highMatchCount++;
        }

        if (highMatchCount > 0) {
            notificationService.notify(
                    userId,
                    "JOB_MATCH",
                    highMatchCount + " strong job matches ready",
                    "Our AI matching engine identified " + highMatchCount + " active opportunities with >= 80% compatibility for your profile.",
                    "/recommendations"
            );
        }

        saved.sort((a, b) -> Integer.compare(b.getCompatibilityScore(), a.getCompatibilityScore()));
        return saved;
    }

    private ScoreBreakdown evaluateJob(Job job, Set<String> candidateSkills, double candidateYears,
                                       List<Education> educationList, UserProfile profile, UserPreference pref,
                                       List<String> preferredRoles, List<String> preferredLocations,
                                       List<String> preferredTypes, String resumeText) {
        // 1. Skills match (45%) + Role/Description relevance (15% folded into skills/role weighting)
        Map<String, Boolean> jobSkillMap = new LinkedHashMap<>();
        for (JobSkill js : job.getJobSkills()) {
            jobSkillMap.put(js.getSkill().getName(), js.isRequired());
        }
        if (jobSkillMap.isEmpty()) {
            for (String extracted : nlpEngine.extractKnownSkills(job.getTitle() + " " + job.getDescription() + " " + safe(job.getRequirements()))) {
                jobSkillMap.putIfAbsent(extracted, true);
            }
        }

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        double totalWeight = 0;
        double matchedWeight = 0;

        for (Map.Entry<String, Boolean> entry : jobSkillMap.entrySet()) {
            double w = entry.getValue() ? 2.0 : 1.0;
            totalWeight += w;
            boolean hasSkill = candidateSkills.stream().anyMatch(cs -> cs.equalsIgnoreCase(entry.getKey()));
            if (hasSkill) {
                matched.add(entry.getKey());
                matchedWeight += w;
            } else {
                missing.add(entry.getKey());
            }
        }

        int skillsScore = totalWeight > 0 ? (int) Math.round((matchedWeight / totalWeight) * 100.0) : 70;
        int roleMatchBoost = computeRoleAlignment(job, profile, preferredRoles, resumeText);
        int effectiveSkillRoleScore = (int) Math.round(skillsScore * 0.8 + roleMatchBoost * 0.2);

        // 2. Experience score (15%)
        int expScore = computeExperienceScore(candidateYears, job.getMinExperienceYears(), job.getMaxExperienceYears());

        // 3. Education score (10%)
        int eduScore = computeEducationScore(educationList, resumeText, job.getRequiredEducation());

        // 4. Preferences alignment (10%)
        int prefScore = computePreferenceScore(job, pref, preferredLocations, preferredTypes);

        int overall = (int) Math.round(
                effectiveSkillRoleScore * 0.60 +
                expScore * 0.15 +
                eduScore * 0.10 +
                prefScore * 0.15
        );
        overall = Math.max(5, Math.min(99, overall));

        String explanation = buildExplanation(job, overall, matched, missing, expScore, prefScore);
        String tips = buildTips(missing, expScore, job);

        return new ScoreBreakdown(overall, skillsScore, expScore, eduScore, prefScore, matched, missing, explanation, tips);
    }

    private int computeRoleAlignment(Job job, UserProfile profile, List<String> preferredRoles, String resumeText) {
        String titleLower = job.getTitle().toLowerCase(Locale.ROOT);
        if (preferredRoles.stream().anyMatch(r -> titleLower.contains(r.toLowerCase(Locale.ROOT)) || r.toLowerCase(Locale.ROOT).contains(titleLower))) {
            return 95;
        }
        if (profile != null && profile.getCurrentTitle() != null && !profile.getCurrentTitle().isBlank()) {
            String[] words = profile.getCurrentTitle().toLowerCase(Locale.ROOT).split("\\s+");
            for (String w : words) {
                if (w.length() >= 4 && titleLower.contains(w)) return 85;
            }
        }
        if (!resumeText.isBlank()) {
            String lowerResume = resumeText.toLowerCase(Locale.ROOT);
            for (String token : titleLower.split("\\s+")) {
                if (token.length() >= 4 && lowerResume.contains(token)) return 75;
            }
        }
        return 55;
    }

    private int computeExperienceScore(double candidateYears, int minRequired, Integer maxRequired) {
        if (minRequired <= 0) return 90;
        if (candidateYears >= minRequired) {
            if (maxRequired != null && candidateYears > maxRequired + 4) return 80;
            return 95;
        }
        double ratio = candidateYears / Math.max(1.0, minRequired);
        return Math.max(30, (int) Math.round(ratio * 85));
    }

    private int computeEducationScore(List<Education> eduList, String resumeText, String requiredEducation) {
        if (requiredEducation == null || requiredEducation.isBlank()) return 90;
        String req = requiredEducation.toLowerCase(Locale.ROOT);
        String combined = eduList.stream()
                .map(e -> safe(e.getDegree()) + " " + safe(e.getFieldOfStudy()))
                .reduce("", (a, b) -> a + " " + b) + " " + resumeText;
        String lower = combined.toLowerCase(Locale.ROOT);
        if (req.contains("master") || req.contains("phd")) {
            if (lower.contains("master") || lower.contains("m.tech") || lower.contains("m.sc") || lower.contains("phd")) return 95;
            if (lower.contains("bachelor") || lower.contains("b.tech") || lower.contains("b.sc") || lower.contains("b.e")) return 75;
        }
        if (lower.contains("bachelor") || lower.contains("master") || lower.contains("b.tech") || lower.contains("degree") || lower.contains("university")) {
            return 95;
        }
        return eduList.isEmpty() ? 60 : 80;
    }

    private int computePreferenceScore(Job job, UserPreference pref, List<String> preferredLocations, List<String> preferredTypes) {
        if (pref == null) return 75;
        int score = 60;
        if ("ANY".equalsIgnoreCase(pref.getRemotePreference()) || job.getRemoteType().equalsIgnoreCase(pref.getRemotePreference())) {
            score += 15;
        }
        if (preferredLocations.isEmpty() || preferredLocations.stream().anyMatch(l ->
                job.getLocation().toLowerCase(Locale.ROOT).contains(l.toLowerCase(Locale.ROOT)) || "REMOTE".equalsIgnoreCase(job.getRemoteType()))) {
            score += 10;
        }
        if (preferredTypes.isEmpty() || preferredTypes.stream().anyMatch(t -> t.equalsIgnoreCase(job.getEmploymentType()))) {
            score += 10;
        }
        if (pref.getExpectedSalaryMin() == null || job.getSalaryMax() == null
                || job.getSalaryMax().compareTo(pref.getExpectedSalaryMin()) >= 0) {
            score += 5;
        }
        return Math.min(100, score);
    }

    private String buildExplanation(Job job, int overall, List<String> matched, List<String> missing, int expScore, int prefScore) {
        StringBuilder sb = new StringBuilder();
        sb.append(overall).append("% overall match for ").append(job.getTitle()).append(" at ").append(job.getCompany().getName()).append(". ");
        if (!matched.isEmpty()) {
            sb.append("Strong overlap in ").append(String.join(", ", matched.stream().limit(5).toList())).append(". ");
        }
        if (expScore >= 85) {
            sb.append("Your experience level aligns well with the role's requirements. ");
        }
        if (prefScore >= 85) {
            sb.append("Location, work mode, and compensation align with your preferences.");
        }
        if (!missing.isEmpty()) {
            sb.append(" Missing ").append(missing.size()).append(" listed skill(s): ")
                    .append(String.join(", ", missing.stream().limit(4).toList())).append(".");
        }
        return sb.toString().trim();
    }

    private String buildTips(List<String> missing, int expScore, Job job) {
        List<String> tips = new ArrayList<>();
        if (!missing.isEmpty()) {
            tips.add("Consider building hands-on familiarity or highlighting any existing work with: " + String.join(", ", missing.stream().limit(5).toList()) + ".");
        }
        if (expScore < 75) {
            tips.add("Emphasize high-impact projects and measurable technical ownership to bridge the " + job.getMinExperienceYears() + "+ year experience guideline.");
        }
        tips.add("Tailor your resume summary and project descriptions to reflect relevant " + job.getTitle() + " responsibilities without exaggerating qualifications.");
        return String.join(" ", tips);
    }

    private Set<String> collectCandidateSkills(Long userId, Resume activeResume, ResumeExtractedData extracted) {
        Set<String> skills = new LinkedHashSet<>();
        for (UserSkill us : userSkillRepository.findByUserId(userId)) {
            skills.add(us.getSkill().getName());
        }
        if (extracted != null) {
            skills.addAll(readList(extracted.getExtractedSkillsJson()));
        }
        if (activeResume != null && activeResume.getRawText() != null) {
            skills.addAll(nlpEngine.extractKnownSkills(activeResume.getRawText()));
        }
        return skills;
    }

    private double resolveCandidateYears(UserProfile profile, List<WorkExperience> exps) {
        if (profile != null && profile.getYearsOfExperience() != null && profile.getYearsOfExperience().doubleValue() > 0) {
            return profile.getYearsOfExperience().doubleValue();
        }
        return exps.size() * 1.5;
    }

    private RecommendationResponse toResponse(JobRecommendation rec) {
        return new RecommendationResponse(
                rec.getId(),
                jobService.toJobResponse(rec.getJob()),
                rec.getCompatibilityScore(),
                rec.getSkillsScore(),
                rec.getExperienceScore(),
                rec.getEducationScore(),
                rec.getPreferenceScore(),
                readList(rec.getMatchedSkillsJson()),
                readList(rec.getMissingSkillsJson()),
                rec.getExplanation(),
                rec.getImprovementTips(),
                rec.getCalculatedAt()
        );
    }

    private List<String> readList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeList(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private record ScoreBreakdown(int overall, int skills, int experience, int education, int preference,
                                  List<String> matchedSkills, List<String> missingSkills,
                                  String explanation, String improvementTips) {}
}
