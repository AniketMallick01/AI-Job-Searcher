package com.careerpulse.resume.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "resume_extracted_data")
public class ResumeExtractedData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false, unique = true)
    private Resume resume;

    @Column(name = "candidate_name", length = 150)
    private String candidateName;

    @Column(length = 180)
    private String email;

    @Column(length = 50)
    private String phone;

    @Column(length = 150)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Lob
    @Column(name = "career_interests_json", columnDefinition = "LONGTEXT")
    private String careerInterestsJson;

    @Lob
    @Column(name = "extracted_skills_json", columnDefinition = "LONGTEXT")
    private String extractedSkillsJson;

    @Lob
    @Column(name = "extracted_education_json", columnDefinition = "LONGTEXT")
    private String extractedEducationJson;

    @Lob
    @Column(name = "extracted_experience_json", columnDefinition = "LONGTEXT")
    private String extractedExperienceJson;

    @Lob
    @Column(name = "extracted_projects_json", columnDefinition = "LONGTEXT")
    private String extractedProjectsJson;

    @Lob
    @Column(name = "extracted_certifications_json", columnDefinition = "LONGTEXT")
    private String extractedCertificationsJson;

    @Column(name = "ai_provider", nullable = false, length = 50)
    private String aiProvider = "HEURISTIC_NLP";

    @Column(name = "confidence_score", nullable = false)
    private int confidenceScore = 75;

    @Column(name = "user_reviewed", nullable = false)
    private boolean userReviewed = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Resume getResume() { return resume; }
    public void setResume(Resume resume) { this.resume = resume; }
    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getCareerInterestsJson() { return careerInterestsJson; }
    public void setCareerInterestsJson(String careerInterestsJson) { this.careerInterestsJson = careerInterestsJson; }
    public String getExtractedSkillsJson() { return extractedSkillsJson; }
    public void setExtractedSkillsJson(String extractedSkillsJson) { this.extractedSkillsJson = extractedSkillsJson; }
    public String getExtractedEducationJson() { return extractedEducationJson; }
    public void setExtractedEducationJson(String extractedEducationJson) { this.extractedEducationJson = extractedEducationJson; }
    public String getExtractedExperienceJson() { return extractedExperienceJson; }
    public void setExtractedExperienceJson(String extractedExperienceJson) { this.extractedExperienceJson = extractedExperienceJson; }
    public String getExtractedProjectsJson() { return extractedProjectsJson; }
    public void setExtractedProjectsJson(String extractedProjectsJson) { this.extractedProjectsJson = extractedProjectsJson; }
    public String getExtractedCertificationsJson() { return extractedCertificationsJson; }
    public void setExtractedCertificationsJson(String extractedCertificationsJson) { this.extractedCertificationsJson = extractedCertificationsJson; }
    public String getAiProvider() { return aiProvider; }
    public void setAiProvider(String aiProvider) { this.aiProvider = aiProvider; }
    public int getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(int confidenceScore) { this.confidenceScore = confidenceScore; }
    public boolean isUserReviewed() { return userReviewed; }
    public void setUserReviewed(boolean userReviewed) { this.userReviewed = userReviewed; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
