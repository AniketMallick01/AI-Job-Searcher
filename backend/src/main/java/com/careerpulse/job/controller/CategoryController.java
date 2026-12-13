package com.careerpulse.job.controller;

import com.careerpulse.common.dto.ApiResponse;
import com.careerpulse.job.entity.JobCategory;
import com.careerpulse.job.repository.JobCategoryRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Job Categories", description = "List job categories")
public class CategoryController {

    private final JobCategoryRepository categoryRepository;

    public CategoryController(JobCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    @Cacheable("job_categories")
    @Operation(summary = "List all job categories")
    public ResponseEntity<ApiResponse<List<JobCategory>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(categoryRepository.findAllByOrderByNameAsc()));
    }
}
