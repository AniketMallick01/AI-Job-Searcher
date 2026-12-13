package com.careerpulse.user.controller;

import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.security.SecurityUtils;
import com.careerpulse.user.dto.ProfileDtos.*;
import com.careerpulse.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@Tag(name = "User Profile", description = "Manage candidate profile, preferences, skills, education, work experience, projects, and certifications")
public class ProfileController {

    private final UserProfileService profileService;

    public ProfileController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    @Operation(summary = "Get complete candidate profile and completion score")
    public ResponseEntity<ApiResponse<FullProfileResponse>> getProfile() {
        return ResponseEntity.ok(ApiResponse.ok(profileService.getFullProfile(SecurityUtils.getCurrentUserId())));
    }

    @PutMapping
    @Operation(summary = "Update personal and professional profile details")
    public ResponseEntity<ApiResponse<FullProfileResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", profileService.updateProfile(SecurityUtils.getCurrentUserId(), request)));
    }

    @PutMapping("/preferences")
    @Operation(summary = "Update job role, location, salary, and notification preferences")
    public ResponseEntity<ApiResponse<PreferenceDto>> updatePreferences(@Valid @RequestBody PreferenceDto request) {
        return ResponseEntity.ok(ApiResponse.ok("Preferences updated", profileService.updatePreferences(SecurityUtils.getCurrentUserId(), request)));
    }

    @PostMapping("/skills")
    @Operation(summary = "Add or update a skill on candidate profile")
    public ResponseEntity<ApiResponse<SkillDto>> addSkill(@Valid @RequestBody SkillDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Skill saved", profileService.addOrUpdateSkill(SecurityUtils.getCurrentUserId(), request)));
    }

    @DeleteMapping("/skills/{id}")
    @Operation(summary = "Remove a skill from candidate profile")
    public ResponseEntity<ApiResponse<Void>> removeSkill(@PathVariable Long id) {
        profileService.removeSkill(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Skill removed", null));
    }

    @PostMapping("/education")
    public ResponseEntity<ApiResponse<EducationDto>> addEducation(@Valid @RequestBody EducationDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Education added", profileService.saveEducation(SecurityUtils.getCurrentUserId(), null, request)));
    }

    @PutMapping("/education/{id}")
    public ResponseEntity<ApiResponse<EducationDto>> updateEducation(@PathVariable Long id, @Valid @RequestBody EducationDto request) {
        return ResponseEntity.ok(ApiResponse.ok("Education updated", profileService.saveEducation(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @DeleteMapping("/education/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteEducation(@PathVariable Long id) {
        profileService.deleteEducation(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Education deleted", null));
    }

    @PostMapping("/experience")
    public ResponseEntity<ApiResponse<ExperienceDto>> addExperience(@Valid @RequestBody ExperienceDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Experience added", profileService.saveExperience(SecurityUtils.getCurrentUserId(), null, request)));
    }

    @PutMapping("/experience/{id}")
    public ResponseEntity<ApiResponse<ExperienceDto>> updateExperience(@PathVariable Long id, @Valid @RequestBody ExperienceDto request) {
        return ResponseEntity.ok(ApiResponse.ok("Experience updated", profileService.saveExperience(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @DeleteMapping("/experience/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteExperience(@PathVariable Long id) {
        profileService.deleteExperience(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Experience deleted", null));
    }

    @PostMapping("/projects")
    public ResponseEntity<ApiResponse<ProjectDto>> addProject(@Valid @RequestBody ProjectDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Project added", profileService.saveProject(SecurityUtils.getCurrentUserId(), null, request)));
    }

    @PutMapping("/projects/{id}")
    public ResponseEntity<ApiResponse<ProjectDto>> updateProject(@PathVariable Long id, @Valid @RequestBody ProjectDto request) {
        return ResponseEntity.ok(ApiResponse.ok("Project updated", profileService.saveProject(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @DeleteMapping("/projects/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProject(@PathVariable Long id) {
        profileService.deleteProject(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Project deleted", null));
    }

    @PostMapping("/certifications")
    public ResponseEntity<ApiResponse<CertificationDto>> addCertification(@Valid @RequestBody CertificationDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Certification added", profileService.saveCertification(SecurityUtils.getCurrentUserId(), null, request)));
    }

    @PutMapping("/certifications/{id}")
    public ResponseEntity<ApiResponse<CertificationDto>> updateCertification(@PathVariable Long id, @Valid @RequestBody CertificationDto request) {
        return ResponseEntity.ok(ApiResponse.ok("Certification updated", profileService.saveCertification(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @DeleteMapping("/certifications/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCertification(@PathVariable Long id) {
        profileService.deleteCertification(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Certification deleted", null));
    }
}
