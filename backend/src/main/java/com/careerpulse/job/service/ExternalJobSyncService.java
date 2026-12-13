package com.careerpulse.job.service;

import com.careerpulse.ai.service.NlpHeuristicEngine;
import com.careerpulse.config.AppProperties;
import com.careerpulse.job.entity.Company;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.entity.JobCategory;
import com.careerpulse.job.entity.JobSkill;
import com.careerpulse.job.repository.CompanyRepository;
import com.careerpulse.job.repository.JobCategoryRepository;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.user.entity.Skill;
import com.careerpulse.user.service.UserProfileService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ExternalJobSyncService {

    private static final Logger log = LoggerFactory.getLogger(ExternalJobSyncService.class);

    private final AppProperties appProperties;
    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final JobCategoryRepository categoryRepository;
    private final UserProfileService profileService;
    private final NlpHeuristicEngine nlpEngine;

    public ExternalJobSyncService(AppProperties appProperties,
                                  RestClient.Builder restClientBuilder,
                                  ObjectMapper objectMapper,
                                  JobRepository jobRepository,
                                  CompanyRepository companyRepository,
                                  JobCategoryRepository categoryRepository,
                                  UserProfileService profileService,
                                  NlpHeuristicEngine nlpEngine) {
        this.appProperties = appProperties;
        this.restClientBuilder = restClientBuilder;
        this.objectMapper = objectMapper;
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.categoryRepository = categoryRepository;
        this.profileService = profileService;
        this.nlpEngine = nlpEngine;
    }

    @Transactional
    public Map<String, Object> syncExternalJobs(int limit) {
        String apiUrl = appProperties.getExternalJobs().getApiUrl();
        if (apiUrl == null || apiUrl.isBlank()) {
            return Map.of("synced", 0, "status", "SKIPPED", "message", "External jobs API URL is not configured.");
        }

        try {
            String raw = restClientBuilder.build().get().uri(apiUrl).retrieve().body(String.class);
            JsonNode root = objectMapper.readTree(raw);
            JsonNode dataArray = root.has("data") ? root.get("data") : root;
            if (!dataArray.isArray()) {
                return Map.of("synced", 0, "status", "UNSUPPORTED_FORMAT", "message", "External feed did not return an array.");
            }

            JobCategory defaultCategory = categoryRepository.findBySlug("backend-engineering").orElse(null);
            int synced = 0;

            for (JsonNode item : dataArray) {
                if (synced >= limit) break;
                String extId = item.path("slug").asText(item.path("id").asText(""));
                String title = item.path("title").asText("").trim();
                String companyName = item.path("company_name").asText(item.path("company").asText("")).trim();
                String url = item.path("url").asText("").trim();
                if (extId.isBlank() || title.isBlank() || companyName.isBlank() || url.isBlank()) continue;

                if (jobRepository.findBySourceTypeAndExternalJobId("EXTERNAL_API", extId).isPresent()) {
                    continue;
                }

                Company company = companyRepository.findByNameIgnoreCase(companyName).orElseGet(() -> {
                    Company c = new Company();
                    c.setName(companyName);
                    c.setVerified(false);
                    return companyRepository.save(c);
                });

                String cleanDesc = stripHtml(item.path("description").asText(""));
                if (cleanDesc.isBlank()) cleanDesc = title;

                Job job = new Job();
                job.setCompany(company);
                job.setCategory(defaultCategory);
                job.setTitle(truncate(title, 195));
                job.setSlug("ext-" + truncate(extId, 170) + "-" + UUID.randomUUID().toString().substring(0, 6));
                job.setDescription(cleanDesc);
                job.setLocation(truncate(item.path("location").asText("Remote"), 145));
                job.setRemoteType(item.path("remote").asBoolean(false) ? "REMOTE" : "ONSITE");
                job.setEmploymentType("FULL_TIME");
                job.setExperienceLevel("MID");
                job.setApplicationUrl(url);
                job.setSourceType("EXTERNAL_API");
                job.setExternalJobId(extId);
                job.setStatus("ACTIVE");
                job.setPostedAt(LocalDateTime.now());

                Set<String> extractedSkills = new LinkedHashSet<>(nlpEngine.extractKnownSkills(title + " " + cleanDesc));
                if (item.has("tags") && item.get("tags").isArray()) {
                    for (JsonNode tag : item.get("tags")) {
                        String t = tag.asText("").trim();
                        if (!t.isBlank() && t.length() <= 40) extractedSkills.add(t);
                    }
                }

                Set<Long> seen = new HashSet<>();
                for (String skillName : extractedSkills.stream().limit(10).toList()) {
                    Skill skill = profileService.resolveOrCreateSkill(skillName, "TECHNICAL", false);
                    if (seen.add(skill.getId())) {
                        JobSkill js = new JobSkill();
                        js.setJob(job);
                        js.setSkill(skill);
                        js.setRequired(true);
                        js.setWeight(1);
                        job.getJobSkills().add(js);
                    }
                }

                jobRepository.save(job);
                synced++;
            }

            return Map.of("synced", synced, "status", "SUCCESS", "sourceUrl", apiUrl);
        } catch (Exception ex) {
            log.warn("External job sync failed: {}", ex.getMessage());
            return Map.of("synced", 0, "status", "ERROR", "message", ex.getMessage());
        }
    }

    private String stripHtml(String html) {
        return html.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
