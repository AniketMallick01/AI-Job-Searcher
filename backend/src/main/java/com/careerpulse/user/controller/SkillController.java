package com.careerpulse.user.controller;

import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.user.entity.Skill;
import com.careerpulse.user.repository.SkillRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@Tag(name = "Skills Taxonomy", description = "Canonical technical and soft skill catalog")
public class SkillController {

    private final SkillRepository skillRepository;

    public SkillController(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @GetMapping
    @Cacheable("skills_catalog")
    @Operation(summary = "List all skills in the platform taxonomy")
    public ResponseEntity<ApiResponse<List<Skill>>> listSkills() {
        return ResponseEntity.ok(ApiResponse.ok(skillRepository.findAllByOrderByNameAsc()));
    }
}
