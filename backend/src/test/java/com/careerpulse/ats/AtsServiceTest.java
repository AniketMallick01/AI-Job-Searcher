package com.careerpulse.ats;

import com.careerpulse.ai.service.AiOrchestrationService;
import com.careerpulse.ai.service.NlpHeuristicEngine;
import com.careerpulse.ats.dto.AtsDtos.AnalyzeAtsRequest;
import com.careerpulse.ats.dto.AtsDtos.AtsReportResponse;
import com.careerpulse.ats.entity.AtsReport;
import com.careerpulse.ats.repository.AtsReportRepository;
import com.careerpulse.ats.service.AtsPdfExportService;
import com.careerpulse.ats.service.AtsService;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.resume.entity.Resume;
import com.careerpulse.resume.service.DocumentTextExtractor;
import com.careerpulse.resume.service.ResumeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtsServiceTest {

    @Mock private AtsReportRepository reportRepository;
    @Mock private UserRepository userRepository;
    @Mock private ResumeService resumeService;
    @Mock private JobRepository jobRepository;
    @Mock private DocumentTextExtractor textExtractor;
    @Mock private AiOrchestrationService aiService;
    @Mock private NotificationService notificationService;

    private AtsService atsService;
    private AtsPdfExportService pdfExportService;

    @BeforeEach
    void setUp() {
        atsService = new AtsService(
                reportRepository, userRepository, resumeService, jobRepository,
                textExtractor, new NlpHeuristicEngine(), aiService, notificationService
        );
        pdfExportService = new AtsPdfExportService();
    }

    @Test
    void analyze_generatesScoreBreakdownDisclaimerAndValidPdf() {
        User user = new User();
        user.setId(1L);

        Resume resume = new Resume();
        resume.setId(10L);
        resume.setVersionNumber(1);
        resume.setOriginalFileName("alex_resume.pdf");
        resume.setRawText("""
                Alex Morgan
                alex.morgan@example.com | +1 555-333-4444
                EXPERIENCE
                • Built REST APIs with Java, Spring Boot, and MySQL.
                EDUCATION
                Bachelor of Science in Computer Science
                SKILLS
                Java, Spring Boot, SQL, MySQL, REST APIs, Git
                """);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(resumeService.getActiveOrSpecifiedResume(1L, 10L)).thenReturn(resume);
        when(reportRepository.save(any(AtsReport.class))).thenAnswer(inv -> {
            AtsReport r = inv.getArgument(0);
            r.setId(99L);
            return r;
        });

        AnalyzeAtsRequest req = new AnalyzeAtsRequest();
        req.setResumeId(10L);
        req.setTargetJobTitle("Java Developer");
        req.setJobDescriptionText("Seeking a Java Developer with Spring Boot, MySQL, REST APIs, Docker, and Kubernetes experience.");

        AtsReportResponse response = atsService.analyze(1L, req);

        assertThat(response.overallScore()).isBetween(50, 99);
        assertThat(response.matchedSkills()).contains("Java", "Spring Boot", "MySQL", "REST APIs");
        assertThat(response.missingSkills()).contains("Docker", "Kubernetes");
        assertThat(response.contactValid()).isTrue();
        assertThat(response.disclaimer()).contains("estimated indicator");

        byte[] pdfBytes = pdfExportService.generatePdf(response);
        assertThat(pdfBytes.length).isGreaterThan(500);
        assertThat(new String(pdfBytes, 0, 4)).isEqualTo("%PDF");
    }
}
