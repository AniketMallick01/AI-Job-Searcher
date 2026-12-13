package com.careerpulse.job.service;

import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.dto.PagedResponse;
import com.careerpulse.common.exception.BadRequestException;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.job.dto.JobDtos.*;
import com.careerpulse.job.entity.*;
import com.careerpulse.job.repository.*;
import com.careerpulse.user.entity.Skill;
import com.careerpulse.user.service.UserProfileService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final JobCategoryRepository categoryRepository;
    private final JobReportRepository reportRepository;
    private final UserRepository userRepository;
    private final UserProfileService profileService;

    public JobService(JobRepository jobRepository,
                      CompanyRepository companyRepository,
                      JobCategoryRepository categoryRepository,
                      JobReportRepository reportRepository,
                      UserRepository userRepository,
                      UserProfileService profileService) {
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.categoryRepository = categoryRepository;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.profileService = profileService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobResponse> searchJobs(String query, String location, String remoteType,
                                                 String employmentType, String experienceLevel,
                                                 BigDecimal minSalary, Long categoryId,
                                                 String sourceType, String sortBy,
                                                 int page, int size, boolean includeInactive) {
        Sort sort = switch (sortBy == null ? "newest" : sortBy) {
            case "salary_desc" -> Sort.by(Sort.Order.desc("salaryMax"), Sort.Order.desc("postedAt"));
            case "salary_asc" -> Sort.by(Sort.Order.asc("salaryMin"), Sort.Order.desc("postedAt"));
            case "title" -> Sort.by(Sort.Order.asc("title"));
            default -> Sort.by(Sort.Order.desc("featured"), Sort.Order.desc("postedAt"));
        };

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), sort);

        Specification<Job> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!includeInactive) {
                predicates.add(cb.equal(root.get("status"), "ACTIVE"));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                Join<Job, Company> compJoin = root.join("company", JoinType.LEFT);
                Join<Job, JobSkill> skillJoin = root.join("jobSkills", JoinType.LEFT);
                Join<JobSkill, Skill> skillRefJoin = skillJoin.join("skill", JoinType.LEFT);
                cq.distinct(true);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(compJoin.get("name")), pattern),
                        cb.like(cb.lower(skillRefJoin.get("name")), pattern)
                ));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (remoteType != null && !remoteType.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("remoteType")), remoteType.trim().toUpperCase(Locale.ROOT)));
            }
            if (employmentType != null && !employmentType.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("employmentType")), employmentType.trim().toUpperCase(Locale.ROOT)));
            }
            if (experienceLevel != null && !experienceLevel.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("experienceLevel")), experienceLevel.trim().toUpperCase(Locale.ROOT)));
            }
            if (minSalary != null) {
                predicates.add(cb.or(
                        cb.greaterThanOrEqualTo(root.get("salaryMax"), minSalary),
                        cb.greaterThanOrEqualTo(root.get("salaryMin"), minSalary)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (sourceType != null && !sourceType.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("sourceType")), sourceType.trim().toUpperCase(Locale.ROOT)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<JobResponse> results = jobRepository.findAll(spec, pageable).map(this::toJobResponse);
        return PagedResponse.from(results);
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(Long id) {
        Job job = jobRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        return toJobResponse(job);
    }

    @Transactional
    public JobResponse createOrUpdateJob(Long id, Long actorUserId, SaveJobRequest req) {
        Job job = id != null
                ? jobRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job not found"))
                : new Job();

        Company company;
        if (req.getCompanyId() != null) {
            company = companyRepository.findById(req.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        } else if (req.getCompanyName() != null && !req.getCompanyName().isBlank()) {
            String cname = req.getCompanyName().trim();
            company = companyRepository.findByNameIgnoreCase(cname).orElseGet(() -> {
                Company c = new Company();
                c.setName(cname);
                c.setVerified(false);
                return companyRepository.save(c);
            });
        } else {
            throw new BadRequestException("Company ID or company name is required.");
        }

        JobCategory category = req.getCategoryId() != null
                ? categoryRepository.findById(req.getCategoryId()).orElse(null)
                : null;

        if (id == null) {
            job.setSlug(generateUniqueSlug(req.getTitle()));
            job.setPostedAt(LocalDateTime.now());
            if (actorUserId != null) {
                job.setCreatedBy(userRepository.findById(actorUserId).orElse(null));
            }
        }

        job.setCompany(company);
        job.setCategory(category);
        job.setTitle(req.getTitle().trim());
        job.setDescription(req.getDescription().trim());
        job.setRequirements(req.getRequirements());
        job.setResponsibilities(req.getResponsibilities());
        job.setLocation(req.getLocation().trim());
        job.setRemoteType(upperOrDefault(req.getRemoteType(), "ONSITE"));
        job.setEmploymentType(upperOrDefault(req.getEmploymentType(), "FULL_TIME"));
        job.setExperienceLevel(upperOrDefault(req.getExperienceLevel(), "MID"));
        job.setMinExperienceYears(Math.max(0, req.getMinExperienceYears()));
        job.setMaxExperienceYears(req.getMaxExperienceYears());
        job.setRequiredEducation(req.getRequiredEducation());
        job.setSalaryMin(req.getSalaryMin());
        job.setSalaryMax(req.getSalaryMax());
        job.setSalaryCurrency(upperOrDefault(req.getSalaryCurrency(), "USD"));
        job.setApplicationUrl(req.getApplicationUrl());
        job.setSourceType(upperOrDefault(req.getSourceType(), "INTERNAL"));
        job.setStatus(upperOrDefault(req.getStatus(), "ACTIVE"));
        job.setFeatured(req.isFeatured());

        job.getJobSkills().clear();
        Set<Long> seenSkillIds = new HashSet<>();
        addJobSkills(job, req.getRequiredSkills(), true, 2, seenSkillIds);
        addJobSkills(job, req.getPreferredSkills(), false, 1, seenSkillIds);

        job = jobRepository.save(job);
        return toJobResponse(job);
    }

    @Transactional
    public void deleteJob(Long id) {
        Job job = jobRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        jobRepository.delete(job);
    }

    @Transactional
    public void reportJob(Long jobId, Long userId, ReportJobRequest req) {
        Job job = jobRepository.findById(jobId).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        User user = userRepository.findById(userId).orElse(null);

        JobReport report = new JobReport();
        report.setJob(job);
        report.setReportedBy(user);
        report.setReason(req.getReason().trim());
        report.setDescription(req.getDescription());
        report.setStatus("OPEN");
        reportRepository.save(report);
    }

    private void addJobSkills(Job job, List<String> names, boolean required, int weight, Set<Long> seenSkillIds) {
        if (names == null) return;
        for (String name : names) {
            if (name == null || name.isBlank()) continue;
            Skill skill = profileService.resolveOrCreateSkill(name, "TECHNICAL", false);
            if (seenSkillIds.add(skill.getId())) {
                JobSkill js = new JobSkill();
                js.setJob(job);
                js.setSkill(skill);
                js.setRequired(required);
                js.setWeight(weight);
                job.getJobSkills().add(js);
            }
        }
    }

    private String generateUniqueSlug(String title) {
        String base = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (base.length() > 160) base = base.substring(0, 160);
        return base + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String upperOrDefault(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim().toUpperCase(Locale.ROOT);
    }

    public JobResponse toJobResponse(Job j) {
        Company c = j.getCompany();
        CompanyDto companyDto = new CompanyDto(
                c.getId(), c.getName(), c.getIndustry(), c.getWebsite(),
                c.getHeadquarters(), c.getCompanySize(), c.getDescription(), c.getLogoUrl(), c.isVerified()
        );
        JobCategory cat = j.getCategory();
        CategoryDto categoryDto = cat == null ? null : new CategoryDto(cat.getId(), cat.getName(), cat.getSlug(), cat.getDescription());
        List<JobSkillDto> skills = j.getJobSkills().stream()
                .map(js -> new JobSkillDto(js.getSkill().getId(), js.getSkill().getName(), js.isRequired(), js.getWeight()))
                .toList();

        return new JobResponse(
                j.getId(), j.getTitle(), j.getSlug(), j.getDescription(), j.getRequirements(), j.getResponsibilities(),
                j.getLocation(), j.getRemoteType(), j.getEmploymentType(), j.getExperienceLevel(),
                j.getMinExperienceYears(), j.getMaxExperienceYears(), j.getRequiredEducation(),
                j.getSalaryMin(), j.getSalaryMax(), j.getSalaryCurrency(), j.getApplicationUrl(),
                j.getSourceType(), j.getStatus(), j.isFeatured(), j.getPostedAt(),
                companyDto, categoryDto, skills
        );
    }
}
