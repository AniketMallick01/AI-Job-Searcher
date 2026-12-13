package com.careerpulse.application.service;

import com.careerpulse.application.dto.ApplicationDtos.*;
import com.careerpulse.application.entity.JobApplication;
import com.careerpulse.application.entity.SavedJob;
import com.careerpulse.application.repository.JobApplicationRepository;
import com.careerpulse.application.repository.SavedJobRepository;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.exception.BadRequestException;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.job.service.JobService;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.resume.entity.Resume;
import com.careerpulse.resume.repository.ResumeRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ApplicationService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "SAVED", "APPLIED", "UNDER_REVIEW", "INTERVIEW_SCHEDULED", "SELECTED", "REJECTED"
    );

    private final SavedJobRepository savedJobRepository;
    private final JobApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final JobService jobService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public ApplicationService(SavedJobRepository savedJobRepository,
                              JobApplicationRepository applicationRepository,
                              UserRepository userRepository,
                              JobRepository jobRepository,
                              ResumeRepository resumeRepository,
                              JobService jobService,
                              NotificationService notificationService,
                              ObjectMapper objectMapper) {
        this.savedJobRepository = savedJobRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.resumeRepository = resumeRepository;
        this.jobService = jobService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<SavedJobResponse> listSavedJobs(Long userId) {
        return savedJobRepository.findByUserIdOrderBySavedAtDesc(userId).stream()
                .map(s -> new SavedJobResponse(s.getId(), jobService.toJobResponse(s.getJob()), s.getNotes(), s.getSavedAt()))
                .toList();
    }

    @Transactional
    public SavedJobResponse saveJob(Long userId, SaveJobRequest req) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Job job = jobRepository.findById(req.getJobId()).orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        SavedJob saved = savedJobRepository.findByUserIdAndJobId(userId, job.getId()).orElseGet(SavedJob::new);
        saved.setUser(user);
        saved.setJob(job);
        saved.setNotes(req.getNotes());
        saved = savedJobRepository.save(saved);
        return new SavedJobResponse(saved.getId(), jobService.toJobResponse(job), saved.getNotes(), saved.getSavedAt());
    }

    @Transactional
    public void unsaveJob(Long userId, Long jobId) {
        savedJobRepository.findByUserIdAndJobId(userId, jobId).ifPresent(savedJobRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listApplications(Long userId, String statusFilter) {
        return applicationRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .filter(a -> statusFilter == null || statusFilter.isBlank() || a.getStatus().equalsIgnoreCase(statusFilter))
                .map(this::toApplicationResponse)
                .toList();
    }

    @Transactional
    public ApplicationResponse createOrUpdateApplication(Long userId, ApplyJobRequest req) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Job job = jobRepository.findById(req.getJobId()).orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        String status = validateStatus(req.getStatus() == null ? "APPLIED" : req.getStatus());
        Resume resume = req.getResumeId() != null
                ? resumeRepository.findByIdAndUserId(req.getResumeId(), userId).orElse(null)
                : resumeRepository.findFirstByUserIdAndActiveTrue(userId).orElse(null);

        JobApplication app = applicationRepository.findByUserIdAndJobId(userId, job.getId())
                .orElseGet(JobApplication::new);

        boolean isNew = app.getId() == null;
        app.setUser(user);
        app.setJob(job);
        app.setResume(resume);
        app.setStatus(status);
        if ("APPLIED".equals(status) && app.getAppliedAt() == null) {
            app.setAppliedAt(LocalDateTime.now());
        }
        app.setInterviewAt(req.getInterviewAt());
        if (req.getReminderAt() != null) {
            app.setReminderAt(req.getReminderAt());
            app.setReminderSent(false);
        }
        app.setApplicationUrlUsed(job.getApplicationUrl());
        if (req.getNotes() != null) app.setNotes(req.getNotes());

        List<StatusEvent> history = readHistory(app.getStatusHistoryJson());
        history.add(new StatusEvent(status, LocalDateTime.now().toString(),
                isNew ? "Application created" : "Status set to " + status));
        app.setStatusHistoryJson(writeHistory(history));

        app = applicationRepository.save(app);

        notificationService.notify(
                userId,
                "APPLICATION_STATUS",
                "Application tracked: " + job.getTitle(),
                "Your application at " + job.getCompany().getName() + " is marked as " + status.replace('_', ' ') + ".",
                "/applications"
        );

        return toApplicationResponse(app);
    }

    @Transactional
    public ApplicationResponse updateApplication(Long userId, Long applicationId, UpdateApplicationRequest req) {
        JobApplication app = applicationRepository.findByIdAndUserId(applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        List<StatusEvent> history = readHistory(app.getStatusHistoryJson());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            String nextStatus = validateStatus(req.getStatus());
            if (!nextStatus.equals(app.getStatus())) {
                app.setStatus(nextStatus);
                if ("APPLIED".equals(nextStatus) && app.getAppliedAt() == null) {
                    app.setAppliedAt(LocalDateTime.now());
                }
                history.add(new StatusEvent(nextStatus, LocalDateTime.now().toString(), "Status updated to " + nextStatus));
                notificationService.notify(
                        userId,
                        "APPLICATION_STATUS",
                        "Status updated: " + app.getJob().getTitle(),
                        "Application at " + app.getJob().getCompany().getName() + " moved to " + nextStatus.replace('_', ' ') + ".",
                        "/applications"
                );
            }
        }
        if (req.getInterviewAt() != null) {
            app.setInterviewAt(req.getInterviewAt());
        }
        if (req.getReminderAt() != null) {
            app.setReminderAt(req.getReminderAt());
            app.setReminderSent(false);
        }
        if (req.getNotes() != null) {
            app.setNotes(req.getNotes());
        }
        app.setStatusHistoryJson(writeHistory(history));
        app = applicationRepository.save(app);
        return toApplicationResponse(app);
    }

    @Transactional
    public void deleteApplication(Long userId, Long applicationId) {
        JobApplication app = applicationRepository.findByIdAndUserId(applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        applicationRepository.delete(app);
    }

    @Scheduled(fixedDelay = 300000)
    @Transactional
    public void dispatchDueReminders() {
        List<JobApplication> due = applicationRepository.findByReminderSentFalseAndReminderAtBefore(LocalDateTime.now());
        for (JobApplication app : due) {
            notificationService.notify(
                    app.getUser().getId(),
                    "INTERVIEW_REMINDER",
                    "Application Reminder: " + app.getJob().getTitle(),
                    "Reminder for your application at " + app.getJob().getCompany().getName()
                            + (app.getInterviewAt() != null ? " (Interview: " + app.getInterviewAt() + ")" : ""),
                    "/applications"
            );
            app.setReminderSent(true);
            applicationRepository.save(app);
        }
    }

    public ApplicationResponse toApplicationResponse(JobApplication app) {
        return new ApplicationResponse(
                app.getId(),
                jobService.toJobResponse(app.getJob()),
                app.getResume() != null ? app.getResume().getId() : null,
                app.getStatus(),
                app.getAppliedAt(),
                app.getInterviewAt(),
                app.getReminderAt(),
                app.getApplicationUrlUsed(),
                app.getNotes(),
                readHistory(app.getStatusHistoryJson()),
                app.getCreatedAt(),
                app.getUpdatedAt()
        );
    }

    private String validateStatus(String raw) {
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(upper)) {
            throw new BadRequestException("Invalid application status: " + raw);
        }
        return upper;
    }

    private List<StatusEvent> readHistory(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return new ArrayList<>();
        }
    }

    private String writeHistory(List<StatusEvent> events) {
        try {
            return objectMapper.writeValueAsString(events);
        } catch (Exception ex) {
            return "[]";
        }
    }
}
