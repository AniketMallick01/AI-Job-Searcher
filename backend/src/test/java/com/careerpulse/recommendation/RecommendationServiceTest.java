package com.careerpulse.recommendation;

import com.careerpulse.ai.service.AiOrchestrationService;
import com.careerpulse.ai.service.NlpHeuristicEngine;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.job.entity.Company;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.entity.JobSkill;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.job.service.JobService;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.recommendation.entity.JobRecommendation;
import com.careerpulse.recommendation.repository.JobRecommendationRepository;
import com.careerpulse.recommendation.service.RecommendationService;
import com.careerpulse.resume.repository.ResumeExtractedDataRepository;
import com.careerpulse.resume.repository.ResumeRepository;
import com.careerpulse.user.entity.Skill;
import com.careerpulse.user.entity.UserProfile;
import com.careerpulse.user.entity.UserSkill;
import com.careerpulse.user.repository.*;
import com.careerpulse.user.service.UserProfileService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock private JobRecommendationRepository recommendationRepository;
    @Mock private JobRepository jobRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository profileRepository;
    @Mock private UserPreferenceRepository preferenceRepository;
    @Mock private UserSkillRepository userSkillRepository;
    @Mock private EducationRepository educationRepository;
    @Mock private WorkExperienceRepository experienceRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ResumeExtractedDataRepository extractedDataRepository;
    @Mock private UserProfileService profileService;
    @Mock private JobService jobService;
    @Mock private AiOrchestrationService aiService;
    @Mock private NotificationService notificationService;

    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        recommendationService = new RecommendationService(
                recommendationRepository, jobRepository, userRepository, profileRepository,
                preferenceRepository, userSkillRepository, educationRepository, experienceRepository,
                resumeRepository, extractedDataRepository, profileService, jobService,
                new NlpHeuristicEngine(), aiService, notificationService, new ObjectMapper()
        );
    }

    @Test
    void recalculateForUser_scoresSkillOverlapAndIdentifiesGaps() {
        User user = new User();
        user.setId(1L);
        user.setEmail("dev@example.com");

        UserProfile profile = new UserProfile();
        profile.setCurrentTitle("Java Developer");
        profile.setYearsOfExperience(new BigDecimal("3.0"));

        UserSkill javaSkill = makeUserSkill("Java");
        UserSkill springSkill = makeUserSkill("Spring Boot");

        Company company = new Company();
        company.setId(10L);
        company.setName("Acme Tech");

        Job job = new Job();
        job.setId(100L);
        job.setTitle("Java Backend Developer");
        job.setCompany(company);
        job.setDescription("Build Java Spring Boot and Docker services");
        job.setLocation("Remote");
        job.setRemoteType("REMOTE");
        job.setEmploymentType("FULL_TIME");
        job.setMinExperienceYears(2);
        job.setStatus("ACTIVE");
        job.setJobSkills(List.of(makeJobSkill(job, "Java"), makeJobSkill(job, "Spring Boot"), makeJobSkill(job, "Docker")));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(preferenceRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(resumeRepository.findFirstByUserIdAndActiveTrue(1L)).thenReturn(Optional.empty());
        when(userSkillRepository.findByUserId(1L)).thenReturn(List.of(javaSkill, springSkill));
        when(experienceRepository.findByUserIdOrderByStartDateDesc(1L)).thenReturn(List.of());
        when(educationRepository.findByUserIdOrderByStartDateDesc(1L)).thenReturn(List.of());
        when(jobRepository.findByStatusOrderByPostedAtDesc("ACTIVE")).thenReturn(List.of(job));
        when(recommendationRepository.findByUserIdAndJobId(1L, 100L)).thenReturn(Optional.empty());
        when(recommendationRepository.save(any(JobRecommendation.class))).thenAnswer(inv -> inv.getArgument(0));

        List<JobRecommendation> results = recommendationService.recalculateForUser(1L);

        assertThat(results).hasSize(1);
        JobRecommendation rec = results.get(0);
        assertThat(rec.getCompatibilityScore()).isGreaterThan(60);
        assertThat(rec.getMatchedSkillsJson()).contains("Java", "Spring Boot");
        assertThat(rec.getMissingSkillsJson()).contains("Docker");
        assertThat(rec.getExplanation()).contains("Java Backend Developer");
    }

    private UserSkill makeUserSkill(String name) {
        Skill s = new Skill();
        s.setName(name);
        s.setNormalizedName(name.toLowerCase());
        UserSkill us = new UserSkill();
        us.setSkill(s);
        return us;
    }

    private JobSkill makeJobSkill(Job job, String name) {
        Skill s = new Skill();
        s.setName(name);
        s.setNormalizedName(name.toLowerCase());
        JobSkill js = new JobSkill();
        js.setJob(job);
        js.setSkill(s);
        js.setRequired(true);
        return js;
    }
}
