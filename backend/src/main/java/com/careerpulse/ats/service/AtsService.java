package com.careerpulse.ats.service;

import com.careerpulse.ai.service.AiOrchestrationService;
import com.careerpulse.ai.service.NlpHeuristicEngine;
import com.careerpulse.ats.dto.AtsDtos.*;
import com.careerpulse.ats.entity.AtsReport;
import com.careerpulse.ats.entity.AtsReportDetail;
import com.careerpulse.ats.repository.AtsReportRepository;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.exception.BadRequestException;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.resume.entity.Resume;
import com.careerpulse.resume.service.DocumentTextExtractor;
import com.careerpulse.resume.service.ResumeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class AtsService {

    public static final String ATS_DISCLAIMER =
            "Important: This ATS compatibility score is an estimated indicator generated from keyword, skill, section, and formatting heuristics. It does not represent the exact proprietary scoring mechanism used by any specific employer's Applicant Tracking System.";

    private final AtsReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ResumeService resumeService;
    private final JobRepository jobRepository;
    private final DocumentTextExtractor textExtractor;
    private final NlpHeuristicEngine nlpEngine;
    private final AiOrchestrationService aiService;
    private final NotificationService notificationService;

    public AtsService(AtsReportRepository reportRepository,
                      UserRepository userRepository,
                      ResumeService resumeService,
                      JobRepository jobRepository,
                      DocumentTextExtractor textExtractor,
                      NlpHeuristicEngine nlpEngine,
                      AiOrchestrationService aiService,
                      NotificationService notificationService) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.resumeService = resumeService;
        this.jobRepository = jobRepository;
        this.textExtractor = textExtractor;
        this.nlpEngine = nlpEngine;
        this.aiService = aiService;
        this.notificationService = notificationService;
    }

    @Transactional
    public AtsReportResponse analyze(Long userId, AnalyzeAtsRequest req) {
        long start = System.currentTimeMillis();
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Resume resume = resumeService.getActiveOrSpecifiedResume(userId, req.getResumeId());
        String resumeText = resume.getRawText();
        if (resumeText == null || resumeText.isBlank()) {
            throw new BadRequestException("Selected resume contains no extractable text.");
        }

        Job job = req.getJobId() != null ? jobRepository.findById(req.getJobId()).orElse(null) : null;
        String jdText = req.getJobDescriptionText().trim();
        String targetTitle = (req.getTargetJobTitle() != null && !req.getTargetJobTitle().isBlank())
                ? req.getTargetJobTitle().trim()
                : (job != null ? job.getTitle() : "Target Role");

        AtsReport report = evaluateAndBuildReport(user, resume, job, targetTitle, resumeText, jdText);
        report = reportRepository.save(report);
        aiService.recordNonLlmUsage(userId, "ATS_CHECK", System.currentTimeMillis() - start);

        notificationService.notify(
                userId,
                "ATS_COMPLETE",
                "ATS Report Ready (" + report.getOverallScore() + "/100)",
                "Completed ATS compatibility check for " + targetTitle + " using resume v" + resume.getVersionNumber() + ".",
                "/ats"
        );

        return toResponse(report);
    }

    @Transactional
    public AtsReportResponse analyzeWithUploadedResume(Long userId, MultipartFile file, String targetTitle, String jobDescriptionText) {
        var uploaded = resumeService.uploadAndParse(userId, file);
        AnalyzeAtsRequest req = new AnalyzeAtsRequest();
        req.setResumeId(uploaded.id());
        req.setTargetJobTitle(targetTitle);
        req.setJobDescriptionText(jobDescriptionText);
        return analyze(userId, req);
    }

    @Transactional(readOnly = true)
    public List<AtsReportResponse> listUserReports(Long userId) {
        return reportRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AtsReportResponse getReport(Long userId, Long reportId) {
        return toResponse(getOwnedReport(userId, reportId));
    }

    @Transactional(readOnly = true)
    public AtsReport getOwnedReport(Long userId, Long reportId) {
        return reportRepository.findByIdAndUserId(reportId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ATS report not found"));
    }

    private AtsReport evaluateAndBuildReport(User user, Resume resume, Job job, String targetTitle,
                                             String resumeText, String jdText) {
        String lowerResume = resumeText.toLowerCase(Locale.ROOT);
        String lowerJd = jdText.toLowerCase(Locale.ROOT);

        // 1. Skills Compatibility
        List<String> jdSkills = nlpEngine.extractKnownSkills(jdText);
        List<String> resumeSkills = nlpEngine.extractKnownSkills(resumeText);
        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        for (String skill : jdSkills) {
            if (resumeSkills.stream().anyMatch(rs -> rs.equalsIgnoreCase(skill))) {
                matchedSkills.add(skill);
            } else {
                missingSkills.add(skill);
            }
        }
        int skillsScore = jdSkills.isEmpty() ? 80 : (int) Math.round((matchedSkills.size() * 100.0) / jdSkills.size());

        // 2. Keyword Compatibility
        List<String> jdKeywords = nlpEngine.extractImportantKeywords(jdText, 25);
        List<String> matchedKeywords = new ArrayList<>();
        List<String> missingKeywords = new ArrayList<>();
        for (String kw : jdKeywords) {
            if (lowerResume.contains(kw.toLowerCase(Locale.ROOT))) {
                matchedKeywords.add(kw);
            } else {
                missingKeywords.add(kw);
            }
        }
        int keywordScore = jdKeywords.isEmpty() ? 75 : (int) Math.round((matchedKeywords.size() * 100.0) / jdKeywords.size());

        // 3. Experience Relevance
        int experienceScore = evaluateExperience(lowerResume, lowerJd, targetTitle);

        // 4. Education Compatibility
        int educationScore = evaluateEducation(lowerResume, lowerJd);

        // 5. Contact & Section Completeness + Formatting
        boolean hasEmail = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}").matcher(resumeText).find();
        boolean hasPhone = Pattern.compile("(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3}\\)?[\\s.-]?)?\\d{3}[\\s.-]?\\d{4}").matcher(resumeText).find();
        boolean contactValid = hasEmail && hasPhone;

        FormattingEval formatting = evaluateFormatting(resumeText, lowerResume, contactValid);

        int overall = (int) Math.round(
                skillsScore * 0.35 +
                keywordScore * 0.25 +
                experienceScore * 0.20 +
                educationScore * 0.10 +
                formatting.score * 0.10
        );
        overall = Math.max(5, Math.min(99, overall));

        AtsReport report = new AtsReport();
        report.setUser(user);
        report.setResume(resume);
        report.setJob(job);
        report.setTargetJobTitle(targetTitle);
        report.setJobDescriptionText(jdText);
        report.setOverallScore(overall);
        report.setSkillsScore(skillsScore);
        report.setKeywordScore(keywordScore);
        report.setExperienceScore(experienceScore);
        report.setEducationScore(educationScore);
        report.setFormattingScore(formatting.score);
        report.setContactValid(contactValid);
        report.setAiProvider("HEURISTIC_NLP");
        report.setDisclaimer(ATS_DISCLAIMER);
        report.setSummaryFeedback(buildSummaryFeedback(overall, skillsScore, keywordScore, formatting.score, missingSkills));

        addDetails(report, "MATCHED_SKILL", matchedSkills, "PASS", "Skill verified in resume");
        addDetails(report, "MISSING_SKILL", missingSkills, "WARNING", "Listed in job description but not detected in resume");
        addDetails(report, "MATCHED_KEYWORD", matchedKeywords, "PASS", "Keyword matched");
        addDetails(report, "MISSING_KEYWORD", missingKeywords, "WARNING", "Important JD term missing from resume");
        for (String check : formatting.sectionChecks) {
            addDetail(report, "SECTION_CHECK", check, check.startsWith("Missing") ? "WARNING" : "PASS", check);
        }
        for (String issue : formatting.issues) {
            addDetail(report, "FORMATTING_ISSUE", "Formatting & Readability", "WARNING", issue);
        }
        for (String suggestion : buildSuggestions(missingSkills, missingKeywords, contactValid, formatting.issues)) {
            addDetail(report, "SUGGESTION", "Actionable Improvement", "INFO", suggestion);
        }

        return report;
    }

    private int evaluateExperience(String lowerResume, String lowerJd, String targetTitle) {
        int score = 60;
        if (lowerResume.contains("experience") || lowerResume.contains("employment") || lowerResume.contains("engineer") || lowerResume.contains("developer")) {
            score += 20;
        }
        String[] titleTokens = targetTitle.toLowerCase(Locale.ROOT).split("\\s+");
        for (String t : titleTokens) {
            if (t.length() >= 4 && lowerResume.contains(t)) {
                score += 10;
                break;
            }
        }
        if (lowerResume.matches(".*\\b\\d+%\\b.*") || lowerResume.matches(".*\\b(improved|built|designed|implemented|led|reduced|scaled)\\b.*")) {
            score += 10;
        }
        return Math.min(98, score);
    }

    private int evaluateEducation(String lowerResume, String lowerJd) {
        boolean hasDegree = lowerResume.contains("bachelor") || lowerResume.contains("master")
                || lowerResume.contains("b.tech") || lowerResume.contains("b.sc") || lowerResume.contains("university")
                || lowerResume.contains("degree") || lowerResume.contains("college");
        if (!lowerJd.contains("bachelor") && !lowerJd.contains("master") && !lowerJd.contains("degree")) {
            return hasDegree ? 95 : 85;
        }
        if (lowerJd.contains("master") || lowerJd.contains("phd")) {
            if (lowerResume.contains("master") || lowerResume.contains("m.tech") || lowerResume.contains("phd")) return 95;
            if (hasDegree) return 80;
        }
        return hasDegree ? 95 : 55;
    }

    private FormattingEval evaluateFormatting(String rawText, String lowerResume, boolean contactValid) {
        int score = 100;
        List<String> issues = new ArrayList<>();
        List<String> sections = new ArrayList<>();

        int wordCount = rawText.trim().split("\\s+").length;
        if (wordCount < 150) {
            score -= 18;
            issues.add("Resume appears too short (" + wordCount + " words). Aim for 300–800 words of concrete project and role detail.");
        } else if (wordCount > 1400) {
            score -= 10;
            issues.add("Resume is very long (" + wordCount + " words). Concise 1–2 page resumes perform better with recruiters.");
        }

        if (!contactValid) {
            score -= 12;
            issues.add("Ensure both a valid email address and phone number appear cleanly in the header.");
        }

        boolean hasExp = lowerResume.contains("experience") || lowerResume.contains("employment");
        boolean hasEdu = lowerResume.contains("education");
        boolean hasSkills = lowerResume.contains("skill");
        boolean hasProjects = lowerResume.contains("project");

        sections.add(hasExp ? "Experience section present" : "Missing clear Experience section heading");
        sections.add(hasEdu ? "Education section present" : "Missing clear Education section heading");
        sections.add(hasSkills ? "Skills section present" : "Missing clear Skills section heading");
        sections.add(hasProjects ? "Projects section present" : "Consider adding a Projects section");

        if (!hasExp) score -= 10;
        if (!hasEdu) score -= 8;
        if (!hasSkills) score -= 8;

        if (!rawText.contains("•") && !rawText.contains("- ")) {
            score -= 8;
            issues.add("Use clear bullet points for work experience and project accomplishments so ATS parsers segment statements cleanly.");
        }

        return new FormattingEval(Math.max(40, score), sections, issues);
    }

    private List<String> buildSuggestions(List<String> missingSkills, List<String> missingKeywords,
                                          boolean contactValid, List<String> formattingIssues) {
        List<String> suggestions = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            suggestions.add("Add verified experience or projects demonstrating missing skills: "
                    + String.join(", ", missingSkills.stream().limit(6).toList()) + " (only if you genuinely possess them).");
        }
        if (!missingKeywords.isEmpty()) {
            suggestions.add("Incorporate relevant domain terms naturally into your summary or role bullets: "
                    + String.join(", ", missingKeywords.stream().limit(6).toList()) + ".");
        }
        if (!contactValid) {
            suggestions.add("Include a professional email address and reachable phone number in plain text at the top of the resume.");
        }
        suggestions.addAll(formattingIssues);
        if (suggestions.isEmpty()) {
            suggestions.add("Strong alignment! Tailor your top 3 bullet points to mirror the role's highest-priority outcomes.");
        }
        return suggestions;
    }

    private String buildSummaryFeedback(int overall, int skillsScore, int keywordScore, int formattingScore, List<String> missingSkills) {
        String tier = overall >= 80 ? "Strong" : overall >= 65 ? "Competitive" : "Needs Tailoring";
        return tier + " ATS compatibility (" + overall + "/100). Skills match is " + skillsScore + "%, keyword match is "
                + keywordScore + "%, and formatting scored " + formattingScore + "%."
                + (missingSkills.isEmpty() ? "" : " Key gaps to address: " + String.join(", ", missingSkills.stream().limit(5).toList()) + ".");
    }

    private void addDetails(AtsReport report, String type, List<String> labels, String severity, String message) {
        for (String label : labels) {
            addDetail(report, type, label, severity, message);
        }
    }

    private void addDetail(AtsReport report, String type, String label, String severity, String message) {
        AtsReportDetail detail = new AtsReportDetail();
        detail.setAtsReport(report);
        detail.setDetailType(type);
        detail.setLabel(label.length() > 175 ? label.substring(0, 175) : label);
        detail.setSeverity(severity);
        detail.setMessage(message);
        report.getDetails().add(detail);
    }

    public AtsReportResponse toResponse(AtsReport r) {
        List<String> matchedSkills = filterLabels(r, "MATCHED_SKILL");
        List<String> missingSkills = filterLabels(r, "MISSING_SKILL");
        List<String> matchedKeywords = filterLabels(r, "MATCHED_KEYWORD");
        List<String> missingKeywords = filterLabels(r, "MISSING_KEYWORD");
        List<String> sectionChecks = filterLabels(r, "SECTION_CHECK");
        List<String> suggestions = r.getDetails().stream()
                .filter(d -> "SUGGESTION".equals(d.getDetailType()))
                .map(AtsReportDetail::getMessage)
                .toList();
        List<AtsDetailDto> details = r.getDetails().stream()
                .map(d -> new AtsDetailDto(d.getDetailType(), d.getLabel(), d.getSeverity(), d.getMessage()))
                .toList();

        String rating = r.getFormattingScore() >= 85 ? "Excellent" : r.getFormattingScore() >= 70 ? "Good" : "Needs Improvement";

        return new AtsReportResponse(
                r.getId(),
                r.getResume() != null ? r.getResume().getId() : null,
                r.getResume() != null ? r.getResume().getOriginalFileName() : null,
                r.getJob() != null ? r.getJob().getId() : null,
                r.getTargetJobTitle(),
                r.getOverallScore(),
                r.getSkillsScore(),
                r.getKeywordScore(),
                r.getExperienceScore(),
                r.getEducationScore(),
                r.getFormattingScore(),
                rating,
                r.isContactValid(),
                r.getAiProvider(),
                r.getSummaryFeedback(),
                r.getDisclaimer(),
                matchedSkills,
                missingSkills,
                matchedKeywords,
                missingKeywords,
                sectionChecks,
                suggestions,
                details,
                r.getCreatedAt()
        );
    }

    private List<String> filterLabels(AtsReport r, String type) {
        return r.getDetails().stream()
                .filter(d -> type.equals(d.getDetailType()))
                .map(AtsReportDetail::getLabel)
                .toList();
    }

    private record FormattingEval(int score, List<String> sectionChecks, List<String> issues) {}
}
