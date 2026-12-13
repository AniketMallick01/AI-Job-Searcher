package com.careerpulse.resume.service;

import com.careerpulse.ai.dto.AiDtos.*;
import com.careerpulse.ai.service.AiOrchestrationService;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.exception.BadRequestException;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.config.AppProperties;
import com.careerpulse.notification.service.NotificationService;
import com.careerpulse.resume.dto.ResumeDtos.ExtractedDataDto;
import com.careerpulse.resume.dto.ResumeDtos.ResumeResponse;
import com.careerpulse.resume.entity.Resume;
import com.careerpulse.resume.entity.ResumeExtractedData;
import com.careerpulse.resume.repository.ResumeExtractedDataRepository;
import com.careerpulse.resume.repository.ResumeRepository;
import com.careerpulse.user.entity.UserProfile;
import com.careerpulse.user.repository.UserProfileRepository;
import com.careerpulse.user.service.UserProfileService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final ResumeExtractedDataRepository extractedDataRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserProfileService profileService;
    private final DocumentTextExtractor textExtractor;
    private final AiOrchestrationService aiService;
    private final NotificationService notificationService;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public ResumeService(ResumeRepository resumeRepository,
                         ResumeExtractedDataRepository extractedDataRepository,
                         UserRepository userRepository,
                         UserProfileRepository profileRepository,
                         UserProfileService profileService,
                         DocumentTextExtractor textExtractor,
                         AiOrchestrationService aiService,
                         NotificationService notificationService,
                         AppProperties appProperties,
                         ObjectMapper objectMapper) {
        this.resumeRepository = resumeRepository;
        this.extractedDataRepository = extractedDataRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.profileService = profileService;
        this.textExtractor = textExtractor;
        this.aiService = aiService;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ResumeResponse uploadAndParse(Long userId, MultipartFile file) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        long maxBytes = appProperties.getUpload().getMaxSizeMb() * 1024L * 1024L;
        String fileType = textExtractor.detectAndValidateType(file, maxBytes);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded file.");
        }

        String rawText = textExtractor.extractText(bytes, fileType);
        if (rawText == null || rawText.isBlank()) {
            throw new BadRequestException("No readable text could be extracted from the uploaded resume.");
        }

        List<Resume> existing = resumeRepository.findByUserIdOrderByVersionNumberDesc(userId);
        for (Resume r : existing) {
            if (r.isActive()) {
                r.setActive(false);
                resumeRepository.save(r);
            }
        }

        int nextVersion = resumeRepository.findMaxVersionByUserId(userId) + 1;
        String safeOrigName = sanitizeFilename(file.getOriginalFilename());
        String storedName = "user-" + userId + "-v" + nextVersion + "-" + UUID.randomUUID() + "." + fileType.toLowerCase(Locale.ROOT);
        Path targetDir = Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
        Path targetFile = targetDir.resolve(storedName).normalize();
        if (!targetFile.startsWith(targetDir)) {
            throw new BadRequestException("Invalid storage path.");
        }

        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, bytes);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to store uploaded resume file.");
        }

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setVersionNumber(nextVersion);
        resume.setFileName(storedName);
        resume.setOriginalFileName(safeOrigName);
        resume.setFileType(fileType);
        resume.setFileSizeBytes(file.getSize());
        resume.setStoragePath(targetFile.toString());
        resume.setActive(true);
        resume.setParseStatus("PARSED");
        resume.setRawText(rawText);
        resume = resumeRepository.save(resume);

        ParsedResumeResult parsed = aiService.parseResume(userId, rawText);
        ResumeExtractedData extracted = new ResumeExtractedData();
        extracted.setResume(resume);
        extracted.setCandidateName(parsed.candidateName());
        extracted.setEmail(parsed.email());
        extracted.setPhone(parsed.phone());
        extracted.setLocation(parsed.location());
        extracted.setSummary(parsed.summary());
        extracted.setCareerInterestsJson(writeJson(parsed.suggestedRoles()));
        List<String> combinedSkills = new ArrayList<>();
        if (parsed.skills() != null) combinedSkills.addAll(parsed.skills());
        if (parsed.softSkills() != null) combinedSkills.addAll(parsed.softSkills());
        extracted.setExtractedSkillsJson(writeJson(combinedSkills));
        extracted.setExtractedEducationJson(writeJson(parsed.education()));
        extracted.setExtractedExperienceJson(writeJson(parsed.experience()));
        extracted.setExtractedProjectsJson(writeJson(parsed.projects()));
        extracted.setExtractedCertificationsJson(writeJson(parsed.certifications()));
        extracted.setAiProvider(parsed.aiProvider());
        extracted.setConfidenceScore(parsed.confidenceScore());
        extracted.setUserReviewed(false);
        extractedDataRepository.save(extracted);

        notificationService.notify(
                userId,
                "RESUME_PARSED",
                "Resume v" + nextVersion + " parsed",
                "Extracted " + combinedSkills.size() + " skills from " + safeOrigName + ". Review and apply updates to your profile.",
                "/resumes"
        );

        return toResumeResponse(resume, extracted);
    }

    @Transactional(readOnly = true)
    public List<ResumeResponse> listUserResumes(Long userId) {
        return resumeRepository.findByUserIdOrderByVersionNumberDesc(userId).stream()
                .map(r -> toResumeResponse(r, extractedDataRepository.findByResumeId(r.getId()).orElse(null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeResponse getResume(Long userId, Long resumeId) {
        Resume r = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        return toResumeResponse(r, extractedDataRepository.findByResumeId(r.getId()).orElse(null));
    }

    @Transactional
    public ResumeResponse updateExtractedData(Long userId, Long resumeId, ExtractedDataDto dto) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        ResumeExtractedData data = extractedDataRepository.findByResumeId(resumeId)
                .orElseGet(() -> {
                    ResumeExtractedData created = new ResumeExtractedData();
                    created.setResume(resume);
                    return created;
                });

        data.setCandidateName(dto.getCandidateName());
        data.setEmail(dto.getEmail());
        data.setPhone(dto.getPhone());
        data.setLocation(dto.getLocation());
        data.setSummary(dto.getSummary());
        data.setExtractedSkillsJson(writeJson(dto.getSkills()));
        data.setCareerInterestsJson(writeJson(dto.getCareerInterests()));
        data.setExtractedEducationJson(writeJson(dto.getEducation()));
        data.setExtractedExperienceJson(writeJson(dto.getExperience()));
        data.setExtractedProjectsJson(writeJson(dto.getProjects()));
        data.setExtractedCertificationsJson(writeJson(dto.getCertifications()));
        data.setUserReviewed(true);
        extractedDataRepository.save(data);

        return toResumeResponse(resume, data);
    }

    @Transactional
    public void applyExtractedToProfile(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        ResumeExtractedData data = extractedDataRepository.findByResumeId(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Extracted resume data not found"));

        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));

        if (hasText(data.getPhone()) && !hasText(profile.getPhone())) profile.setPhone(data.getPhone());
        if (hasText(data.getLocation()) && !hasText(profile.getLocation())) profile.setLocation(data.getLocation());
        if (hasText(data.getSummary())) profile.setSummary(data.getSummary());
        profileRepository.save(profile);

        List<String> skills = readList(data.getExtractedSkillsJson(), new TypeReference<>() {});
        profileService.syncExtractedSkills(userId, skills);
        data.setUserReviewed(true);
        extractedDataRepository.save(data);
    }

    @Transactional
    public ResumeResponse activateResume(Long userId, Long resumeId) {
        List<Resume> all = resumeRepository.findByUserIdOrderByVersionNumberDesc(userId);
        Resume target = null;
        for (Resume r : all) {
            if (r.getId().equals(resumeId)) {
                r.setActive(true);
                target = r;
            } else {
                r.setActive(false);
            }
            resumeRepository.save(r);
        }
        if (target == null) {
            throw new ResourceNotFoundException("Resume not found");
        }
        return toResumeResponse(target, extractedDataRepository.findByResumeId(target.getId()).orElse(null));
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        boolean wasActive = resume.isActive();
        try {
            Files.deleteIfExists(Paths.get(resume.getStoragePath()));
        } catch (IOException ignored) {
        }
        resumeRepository.delete(resume);
        if (wasActive) {
            resumeRepository.findByUserIdOrderByVersionNumberDesc(userId).stream().findFirst().ifPresent(latest -> {
                latest.setActive(true);
                resumeRepository.save(latest);
            });
        }
    }

    public Resume getActiveOrSpecifiedResume(Long userId, Long resumeId) {
        if (resumeId != null) {
            return resumeRepository.findByIdAndUserId(resumeId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        }
        return resumeRepository.findFirstByUserIdAndActiveTrue(userId)
                .orElseThrow(() -> new BadRequestException("Please upload a resume first or specify a resume ID."));
    }

    private ResumeResponse toResumeResponse(Resume r, ResumeExtractedData data) {
        ExtractedDataDto dto = null;
        if (data != null) {
            dto = new ExtractedDataDto();
            dto.setCandidateName(data.getCandidateName());
            dto.setEmail(data.getEmail());
            dto.setPhone(data.getPhone());
            dto.setLocation(data.getLocation());
            dto.setSummary(data.getSummary());
            dto.setSkills(readList(data.getExtractedSkillsJson(), new TypeReference<>() {}));
            dto.setCareerInterests(readList(data.getCareerInterestsJson(), new TypeReference<>() {}));
            dto.setEducation(readList(data.getExtractedEducationJson(), new TypeReference<>() {}));
            dto.setExperience(readList(data.getExtractedExperienceJson(), new TypeReference<>() {}));
            dto.setProjects(readList(data.getExtractedProjectsJson(), new TypeReference<>() {}));
            dto.setCertifications(readList(data.getExtractedCertificationsJson(), new TypeReference<>() {}));
            dto.setAiProvider(data.getAiProvider());
            dto.setConfidenceScore(data.getConfidenceScore());
            dto.setUserReviewed(data.isUserReviewed());
        }
        return new ResumeResponse(
                r.getId(),
                r.getVersionNumber(),
                r.getOriginalFileName(),
                r.getFileType(),
                r.getFileSizeBytes(),
                r.isActive(),
                r.getParseStatus(),
                r.getCreatedAt(),
                dto
        );
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) return "resume.pdf";
        return Paths.get(name).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private String writeJson(Object obj) {
        if (obj == null) return "[]";
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> typeRef) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }
}
