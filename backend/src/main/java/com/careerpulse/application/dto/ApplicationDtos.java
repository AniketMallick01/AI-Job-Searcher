package com.careerpulse.application.dto;

import com.careerpulse.job.dto.JobDtos.JobResponse;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public class ApplicationDtos {

    public record SavedJobResponse(Long id, JobResponse job, String notes, LocalDateTime savedAt) {}

    public record StatusEvent(String status, String timestamp, String note) {}

    public record ApplicationResponse(
            Long id,
            JobResponse job,
            Long resumeId,
            String status,
            LocalDateTime appliedAt,
            LocalDateTime interviewAt,
            LocalDateTime reminderAt,
            String applicationUrlUsed,
            String notes,
            List<StatusEvent> statusHistory,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public static class SaveJobRequest {
        @NotNull(message = "Job ID is required")
        private Long jobId;
        private String notes;
        public Long getJobId() { return jobId; }
        public void setJobId(Long jobId) { this.jobId = jobId; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class ApplyJobRequest {
        @NotNull(message = "Job ID is required")
        private Long jobId;
        private Long resumeId;
        private String status = "APPLIED";
        private LocalDateTime interviewAt;
        private LocalDateTime reminderAt;
        private String notes;

        public Long getJobId() { return jobId; }
        public void setJobId(Long jobId) { this.jobId = jobId; }
        public Long getResumeId() { return resumeId; }
        public void setResumeId(Long resumeId) { this.resumeId = resumeId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getInterviewAt() { return interviewAt; }
        public void setInterviewAt(LocalDateTime interviewAt) { this.interviewAt = interviewAt; }
        public LocalDateTime getReminderAt() { return reminderAt; }
        public void setReminderAt(LocalDateTime reminderAt) { this.reminderAt = reminderAt; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class UpdateApplicationRequest {
        private String status;
        private LocalDateTime interviewAt;
        private LocalDateTime reminderAt;
        private String notes;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getInterviewAt() { return interviewAt; }
        public void setInterviewAt(LocalDateTime interviewAt) { this.interviewAt = interviewAt; }
        public LocalDateTime getReminderAt() { return reminderAt; }
        public void setReminderAt(LocalDateTime reminderAt) { this.reminderAt = reminderAt; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }
}
