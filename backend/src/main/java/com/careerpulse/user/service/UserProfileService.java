package com.careerpulse.user.service;

import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.user.dto.ProfileDtos.*;
import com.careerpulse.user.entity.*;
import com.careerpulse.user.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
public class UserProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final EducationRepository educationRepository;
    private final WorkExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;
    private final CertificationRepository certificationRepository;
    private final ObjectMapper objectMapper;

    public UserProfileService(UserRepository userRepository,
                              UserProfileRepository profileRepository,
                              UserPreferenceRepository preferenceRepository,
                              SkillRepository skillRepository,
                              UserSkillRepository userSkillRepository,
                              EducationRepository educationRepository,
                              WorkExperienceRepository experienceRepository,
                              ProjectRepository projectRepository,
                              CertificationRepository certificationRepository,
                              ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.preferenceRepository = preferenceRepository;
        this.skillRepository = skillRepository;
        this.userSkillRepository = userSkillRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.certificationRepository = certificationRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public FullProfileResponse getFullProfile(Long userId) {
        User user = getUser(userId);
        UserProfile profile = getOrCreateProfile(user);
        UserPreference pref = getOrCreatePreference(user);

        List<SkillDto> skills = userSkillRepository.findByUserId(userId).stream().map(this::toSkillDto).toList();
        List<EducationDto> edu = educationRepository.findByUserIdOrderByStartDateDesc(userId).stream().map(this::toEducationDto).toList();
        List<ExperienceDto> exp = experienceRepository.findByUserIdOrderByStartDateDesc(userId).stream().map(this::toExperienceDto).toList();
        List<ProjectDto> proj = projectRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toProjectDto).toList();
        List<CertificationDto> certs = certificationRepository.findByUserIdOrderByIssueDateDesc(userId).stream().map(this::toCertDto).toList();

        List<String> missing = computeMissingSections(profile, pref, skills, edu, exp);
        int completion = computeCompletion(profile, pref, skills, edu, exp, proj, certs);
        if (profile.getProfileCompletionPct() != completion) {
            profile.setProfileCompletionPct(completion);
            profileRepository.save(profile);
        }

        return new FullProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.isEmailVerified(),
                profile.getPhone(),
                profile.getLocation(),
                profile.getHeadline(),
                profile.getSummary(),
                profile.getLinkedinUrl(),
                profile.getGithubUrl(),
                profile.getPortfolioUrl(),
                profile.getCurrentTitle(),
                profile.getYearsOfExperience(),
                completion,
                missing,
                toPreferenceDto(pref),
                skills,
                edu,
                exp,
                proj,
                certs
        );
    }

    @Transactional
    public FullProfileResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getUser(userId);
        user.setFullName(req.getFullName().trim());
        userRepository.save(user);

        UserProfile profile = getOrCreateProfile(user);
        profile.setPhone(req.getPhone());
        profile.setLocation(req.getLocation());
        profile.setHeadline(req.getHeadline());
        profile.setSummary(req.getSummary());
        profile.setLinkedinUrl(req.getLinkedinUrl());
        profile.setGithubUrl(req.getGithubUrl());
        profile.setPortfolioUrl(req.getPortfolioUrl());
        profile.setCurrentTitle(req.getCurrentTitle());
        if (req.getYearsOfExperience() != null) {
            profile.setYearsOfExperience(req.getYearsOfExperience());
        }
        profileRepository.save(profile);
        return getFullProfile(userId);
    }

    @Transactional
    public PreferenceDto updatePreferences(Long userId, PreferenceDto req) {
        User user = getUser(userId);
        UserPreference pref = getOrCreatePreference(user);
        pref.setPreferredRoles(writeList(req.getPreferredRoles()));
        pref.setPreferredIndustries(writeList(req.getPreferredIndustries()));
        pref.setPreferredLocations(writeList(req.getPreferredLocations()));
        pref.setEmploymentTypes(writeList(req.getEmploymentTypes()));
        pref.setExpectedSalaryMin(req.getExpectedSalaryMin());
        pref.setExpectedSalaryMax(req.getExpectedSalaryMax());
        if (req.getSalaryCurrency() != null && !req.getSalaryCurrency().isBlank()) {
            pref.setSalaryCurrency(req.getSalaryCurrency().toUpperCase(Locale.ROOT));
        }
        if (req.getRemotePreference() != null && !req.getRemotePreference().isBlank()) {
            pref.setRemotePreference(req.getRemotePreference().toUpperCase(Locale.ROOT));
        }
        pref.setEmailNotificationsEnabled(req.isEmailNotificationsEnabled());
        if (req.getJobAlertFrequency() != null && !req.getJobAlertFrequency().isBlank()) {
            pref.setJobAlertFrequency(req.getJobAlertFrequency().toUpperCase(Locale.ROOT));
        }
        preferenceRepository.save(pref);
        recalculateCompletion(userId);
        return toPreferenceDto(pref);
    }

    @Transactional
    public SkillDto addOrUpdateSkill(Long userId, SkillDto req) {
        User user = getUser(userId);
        Skill skill = resolveOrCreateSkill(req.getName(), req.getCategory(), req.isSoftSkill());
        UserSkill userSkill = userSkillRepository.findByUserIdAndSkillId(userId, skill.getId())
                .orElseGet(UserSkill::new);
        userSkill.setUser(user);
        userSkill.setSkill(skill);
        userSkill.setProficiencyLevel(req.getProficiencyLevel() != null ? req.getProficiencyLevel().toUpperCase(Locale.ROOT) : "INTERMEDIATE");
        userSkill.setYearsUsed(req.getYearsUsed());
        userSkill.setSource(req.getSource() != null ? req.getSource() : "MANUAL");
        userSkill = userSkillRepository.save(userSkill);
        recalculateCompletion(userId);
        return toSkillDto(userSkill);
    }

    @Transactional
    public void removeSkill(Long userId, Long userSkillId) {
        userSkillRepository.deleteByUserIdAndId(userId, userSkillId);
        recalculateCompletion(userId);
    }

    @Transactional
    public void syncExtractedSkills(Long userId, List<String> skillNames) {
        if (skillNames == null) return;
        User user = getUser(userId);
        for (String rawName : skillNames) {
            if (rawName == null || rawName.isBlank()) continue;
            Skill skill = resolveOrCreateSkill(rawName.trim(), "TECHNICAL", false);
            if (userSkillRepository.findByUserIdAndSkillId(userId, skill.getId()).isEmpty()) {
                UserSkill us = new UserSkill();
                us.setUser(user);
                us.setSkill(skill);
                us.setProficiencyLevel("INTERMEDIATE");
                us.setSource("RESUME_PARSED");
                userSkillRepository.save(us);
            }
        }
        recalculateCompletion(userId);
    }

    @Transactional
    public EducationDto saveEducation(Long userId, Long id, EducationDto req) {
        User user = getUser(userId);
        Education entity = (id != null)
                ? educationRepository.findByIdAndUserId(id, userId)
                        .orElseThrow(() -> new ResourceNotFoundException("Education entry not found"))
                : new Education();
        entity.setUser(user);
        entity.setInstitution(req.getInstitution());
        entity.setDegree(req.getDegree());
        entity.setFieldOfStudy(req.getFieldOfStudy());
        entity.setStartDate(req.getStartDate());
        entity.setEndDate(req.getEndDate());
        entity.setCurrent(req.isCurrent());
        entity.setGradeOrGpa(req.getGradeOrGpa());
        entity.setDescription(req.getDescription());
        entity = educationRepository.save(entity);
        recalculateCompletion(userId);
        return toEducationDto(entity);
    }

    @Transactional
    public void deleteEducation(Long userId, Long id) {
        Education entity = educationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found"));
        educationRepository.delete(entity);
        recalculateCompletion(userId);
    }

    @Transactional
    public ExperienceDto saveExperience(Long userId, Long id, ExperienceDto req) {
        User user = getUser(userId);
        WorkExperience entity = (id != null)
                ? experienceRepository.findByIdAndUserId(id, userId)
                        .orElseThrow(() -> new ResourceNotFoundException("Work experience entry not found"))
                : new WorkExperience();
        entity.setUser(user);
        entity.setCompanyName(req.getCompanyName());
        entity.setJobTitle(req.getJobTitle());
        entity.setLocation(req.getLocation());
        entity.setEmploymentType(req.getEmploymentType());
        entity.setStartDate(req.getStartDate());
        entity.setEndDate(req.getEndDate());
        entity.setCurrent(req.isCurrent());
        entity.setDescription(req.getDescription());
        entity.setAchievements(req.getAchievements());
        entity = experienceRepository.save(entity);
        recalculateCompletion(userId);
        return toExperienceDto(entity);
    }

    @Transactional
    public void deleteExperience(Long userId, Long id) {
        WorkExperience entity = experienceRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Work experience entry not found"));
        experienceRepository.delete(entity);
        recalculateCompletion(userId);
    }

    @Transactional
    public ProjectDto saveProject(Long userId, Long id, ProjectDto req) {
        User user = getUser(userId);
        Project entity = (id != null)
                ? projectRepository.findByIdAndUserId(id, userId)
                        .orElseThrow(() -> new ResourceNotFoundException("Project not found"))
                : new Project();
        entity.setUser(user);
        entity.setTitle(req.getTitle());
        entity.setRole(req.getRole());
        entity.setTechStack(req.getTechStack());
        entity.setProjectUrl(req.getProjectUrl());
        entity.setStartDate(req.getStartDate());
        entity.setEndDate(req.getEndDate());
        entity.setDescription(req.getDescription());
        entity = projectRepository.save(entity);
        recalculateCompletion(userId);
        return toProjectDto(entity);
    }

    @Transactional
    public void deleteProject(Long userId, Long id) {
        Project entity = projectRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        projectRepository.delete(entity);
        recalculateCompletion(userId);
    }

    @Transactional
    public CertificationDto saveCertification(Long userId, Long id, CertificationDto req) {
        User user = getUser(userId);
        Certification entity = (id != null)
                ? certificationRepository.findByIdAndUserId(id, userId)
                        .orElseThrow(() -> new ResourceNotFoundException("Certification not found"))
                : new Certification();
        entity.setUser(user);
        entity.setName(req.getName());
        entity.setIssuingOrganization(req.getIssuingOrganization());
        entity.setIssueDate(req.getIssueDate());
        entity.setExpiryDate(req.getExpiryDate());
        entity.setCredentialId(req.getCredentialId());
        entity.setCredentialUrl(req.getCredentialUrl());
        entity = certificationRepository.save(entity);
        recalculateCompletion(userId);
        return toCertDto(entity);
    }

    @Transactional
    public void deleteCertification(Long userId, Long id) {
        Certification entity = certificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Certification not found"));
        certificationRepository.delete(entity);
        recalculateCompletion(userId);
    }

    public Skill resolveOrCreateSkill(String rawName, String category, boolean softSkill) {
        String cleanName = rawName.trim();
        String norm = cleanName.toLowerCase(Locale.ROOT);
        return skillRepository.findByNormalizedName(norm).orElseGet(() -> {
            Skill s = new Skill();
            s.setName(cleanName);
            s.setNormalizedName(norm);
            s.setCategory(category != null && !category.isBlank() ? category.toUpperCase(Locale.ROOT) : "TECHNICAL");
            s.setSoftSkill(softSkill);
            return skillRepository.save(s);
        });
    }

    public void recalculateCompletion(Long userId) {
        User user = getUser(userId);
        UserProfile profile = getOrCreateProfile(user);
        UserPreference pref = getOrCreatePreference(user);
        int pct = computeCompletion(
                profile,
                pref,
                userSkillRepository.findByUserId(userId).stream().map(this::toSkillDto).toList(),
                educationRepository.findByUserIdOrderByStartDateDesc(userId).stream().map(this::toEducationDto).toList(),
                experienceRepository.findByUserIdOrderByStartDateDesc(userId).stream().map(this::toExperienceDto).toList(),
                projectRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toProjectDto).toList(),
                certificationRepository.findByUserIdOrderByIssueDateDesc(userId).stream().map(this::toCertDto).toList()
        );
        profile.setProfileCompletionPct(pct);
        profileRepository.save(profile);
    }

    private int computeCompletion(UserProfile p, UserPreference pref,
                                  List<SkillDto> skills, List<EducationDto> edu,
                                  List<ExperienceDto> exp, List<ProjectDto> proj, List<CertificationDto> certs) {
        int score = 10; // Registered account
        if (hasText(p.getPhone())) score += 5;
        if (hasText(p.getLocation())) score += 10;
        if (hasText(p.getHeadline()) || hasText(p.getCurrentTitle())) score += 10;
        if (hasText(p.getSummary())) score += 10;
        if (!skills.isEmpty()) score += (skills.size() >= 5 ? 15 : 10);
        if (!edu.isEmpty()) score += 15;
        if (!exp.isEmpty()) score += 15;
        if (!proj.isEmpty() || !certs.isEmpty()) score += 5;
        if (!readList(pref.getPreferredRoles()).isEmpty() || !readList(pref.getPreferredLocations()).isEmpty()) score += 5;
        return Math.min(100, score);
    }

    private List<String> computeMissingSections(UserProfile p, UserPreference pref,
                                                List<SkillDto> skills, List<EducationDto> edu, List<ExperienceDto> exp) {
        List<String> missing = new ArrayList<>();
        if (!hasText(p.getSummary())) missing.add("Professional Summary");
        if (!hasText(p.getLocation())) missing.add("Location");
        if (skills.size() < 3) missing.add("Technical & Soft Skills (add at least 3)");
        if (edu.isEmpty()) missing.add("Education");
        if (exp.isEmpty()) missing.add("Work Experience");
        if (readList(pref.getPreferredRoles()).isEmpty()) missing.add("Preferred Job Roles");
        return missing;
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserProfile getOrCreateProfile(User user) {
        return profileRepository.findByUserId(user.getId()).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setUser(user);
            p.setYearsOfExperience(BigDecimal.ZERO);
            return profileRepository.save(p);
        });
    }

    private UserPreference getOrCreatePreference(User user) {
        return preferenceRepository.findByUserId(user.getId()).orElseGet(() -> {
            UserPreference pref = new UserPreference();
            pref.setUser(user);
            return preferenceRepository.save(pref);
        });
    }

    public List<String> readList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    private String writeList(List<String> items) {
        if (items == null) return "[]";
        try {
            return objectMapper.writeValueAsString(items.stream().filter(s -> s != null && !s.isBlank()).map(String::trim).distinct().toList());
        } catch (Exception ex) {
            return "[]";
        }
    }

    private PreferenceDto toPreferenceDto(UserPreference pref) {
        PreferenceDto dto = new PreferenceDto();
        dto.setPreferredRoles(readList(pref.getPreferredRoles()));
        dto.setPreferredIndustries(readList(pref.getPreferredIndustries()));
        dto.setPreferredLocations(readList(pref.getPreferredLocations()));
        dto.setEmploymentTypes(readList(pref.getEmploymentTypes()));
        dto.setExpectedSalaryMin(pref.getExpectedSalaryMin());
        dto.setExpectedSalaryMax(pref.getExpectedSalaryMax());
        dto.setSalaryCurrency(pref.getSalaryCurrency());
        dto.setRemotePreference(pref.getRemotePreference());
        dto.setEmailNotificationsEnabled(pref.isEmailNotificationsEnabled());
        dto.setJobAlertFrequency(pref.getJobAlertFrequency());
        return dto;
    }

    private SkillDto toSkillDto(UserSkill us) {
        SkillDto dto = new SkillDto();
        dto.setId(us.getId());
        dto.setSkillId(us.getSkill().getId());
        dto.setName(us.getSkill().getName());
        dto.setCategory(us.getSkill().getCategory());
        dto.setSoftSkill(us.getSkill().isSoftSkill());
        dto.setProficiencyLevel(us.getProficiencyLevel());
        dto.setYearsUsed(us.getYearsUsed());
        dto.setSource(us.getSource());
        return dto;
    }

    private EducationDto toEducationDto(Education e) {
        EducationDto dto = new EducationDto();
        dto.setId(e.getId());
        dto.setInstitution(e.getInstitution());
        dto.setDegree(e.getDegree());
        dto.setFieldOfStudy(e.getFieldOfStudy());
        dto.setStartDate(e.getStartDate());
        dto.setEndDate(e.getEndDate());
        dto.setCurrent(e.isCurrent());
        dto.setGradeOrGpa(e.getGradeOrGpa());
        dto.setDescription(e.getDescription());
        return dto;
    }

    private ExperienceDto toExperienceDto(WorkExperience w) {
        ExperienceDto dto = new ExperienceDto();
        dto.setId(w.getId());
        dto.setCompanyName(w.getCompanyName());
        dto.setJobTitle(w.getJobTitle());
        dto.setLocation(w.getLocation());
        dto.setEmploymentType(w.getEmploymentType());
        dto.setStartDate(w.getStartDate());
        dto.setEndDate(w.getEndDate());
        dto.setCurrent(w.isCurrent());
        dto.setDescription(w.getDescription());
        dto.setAchievements(w.getAchievements());
        return dto;
    }

    private ProjectDto toProjectDto(Project p) {
        ProjectDto dto = new ProjectDto();
        dto.setId(p.getId());
        dto.setTitle(p.getTitle());
        dto.setRole(p.getRole());
        dto.setTechStack(p.getTechStack());
        dto.setProjectUrl(p.getProjectUrl());
        dto.setStartDate(p.getStartDate());
        dto.setEndDate(p.getEndDate());
        dto.setDescription(p.getDescription());
        return dto;
    }

    private CertificationDto toCertDto(Certification c) {
        CertificationDto dto = new CertificationDto();
        dto.setId(c.getId());
        dto.setName(c.getName());
        dto.setIssuingOrganization(c.getIssuingOrganization());
        dto.setIssueDate(c.getIssueDate());
        dto.setExpiryDate(c.getExpiryDate());
        dto.setCredentialId(c.getCredentialId());
        dto.setCredentialUrl(c.getCredentialUrl());
        return dto;
    }
}
