package com.careerpulse.config;

import com.careerpulse.admin.entity.AdminUser;
import com.careerpulse.admin.repository.AdminUserRepository;
import com.careerpulse.auth.entity.Role;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.job.dto.JobDtos.SaveJobRequest;
import com.careerpulse.job.entity.Company;
import com.careerpulse.job.entity.JobCategory;
import com.careerpulse.job.repository.CompanyRepository;
import com.careerpulse.job.repository.JobCategoryRepository;
import com.careerpulse.job.repository.JobRepository;
import com.careerpulse.job.service.JobService;
import com.careerpulse.user.dto.ProfileDtos.*;
import com.careerpulse.user.entity.UserPreference;
import com.careerpulse.user.entity.UserProfile;
import com.careerpulse.user.repository.UserPreferenceRepository;
import com.careerpulse.user.repository.UserProfileRepository;
import com.careerpulse.user.service.UserProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds default demo accounts and clearly marked SAMPLE_DEMO job opportunities
 * when app.seed.demo-users=true so evaluators can test the full workflow immediately.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final UserProfileRepository profileRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final UserProfileService profileService;
    private final CompanyRepository companyRepository;
    private final JobCategoryRepository categoryRepository;
    private final JobRepository jobRepository;
    private final JobService jobService;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(AppProperties appProperties,
                          UserRepository userRepository,
                          AdminUserRepository adminUserRepository,
                          UserProfileRepository profileRepository,
                          UserPreferenceRepository preferenceRepository,
                          UserProfileService profileService,
                          CompanyRepository companyRepository,
                          JobCategoryRepository categoryRepository,
                          JobRepository jobRepository,
                          JobService jobService,
                          PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
        this.profileRepository = profileRepository;
        this.preferenceRepository = preferenceRepository;
        this.profileService = profileService;
        this.companyRepository = companyRepository;
        this.categoryRepository = categoryRepository;
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isDemoUsers()) {
            return;
        }

        User admin = seedAdmin();
        seedDemoSeeker();
        seedSampleJobs(admin);
    }

    private User seedAdmin() {
        String email = appProperties.getSeed().getAdminEmail();
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setFullName("Platform Administrator");
            u.setPasswordHash(passwordEncoder.encode(appProperties.getSeed().getAdminPassword()));
            u.setRole(Role.ADMIN);
            u.setEmailVerified(true);
            u.setEnabled(true);
            u = userRepository.save(u);

            AdminUser au = new AdminUser();
            au.setUser(u);
            au.setAdminLevel("SUPER_ADMIN");
            au.setDepartment("Platform Operations");
            adminUserRepository.save(au);

            UserProfile p = new UserProfile();
            p.setUser(u);
            p.setCurrentTitle("System Administrator");
            p.setProfileCompletionPct(100);
            profileRepository.save(p);

            log.info("Seeded default admin account: {}", email);
            return u;
        });
    }

    private void seedDemoSeeker() {
        String email = appProperties.getSeed().getSeekerEmail();
        if (userRepository.existsByEmailIgnoreCase(email)) return;

        User u = new User();
        u.setEmail(email);
        u.setFullName("Alex Morgan");
        u.setPasswordHash(passwordEncoder.encode(appProperties.getSeed().getSeekerPassword()));
        u.setRole(Role.JOB_SEEKER);
        u.setEmailVerified(true);
        u.setEnabled(true);
        u = userRepository.save(u);

        UserProfile p = new UserProfile();
        p.setUser(u);
        p.setPhone("+1-555-0148");
        p.setLocation("Austin, TX / Remote");
        p.setCurrentTitle("Java Backend Developer");
        p.setHeadline("Java 21 & Spring Boot Engineer | REST APIs, MySQL, Microservices");
        p.setSummary("Backend software engineer with 3 years of experience designing scalable REST APIs using Java, Spring Boot, Hibernate, and MySQL.");
        p.setYearsOfExperience(new BigDecimal("3.0"));
        profileRepository.save(p);

        UserPreference pref = new UserPreference();
        pref.setUser(u);
        preferenceRepository.save(pref);

        PreferenceDto prefDto = new PreferenceDto();
        prefDto.setPreferredRoles(List.of("Java Developer", "Backend Developer", "Software Engineer"));
        prefDto.setPreferredIndustries(List.of("FinTech", "Enterprise SaaS", "Cloud Infrastructure"));
        prefDto.setPreferredLocations(List.of("Remote", "Austin, TX", "San Francisco, CA"));
        prefDto.setEmploymentTypes(List.of("FULL_TIME"));
        prefDto.setExpectedSalaryMin(new BigDecimal("105000"));
        prefDto.setExpectedSalaryMax(new BigDecimal("145000"));
        prefDto.setRemotePreference("HYBRID");
        profileService.updatePreferences(u.getId(), prefDto);

        for (String skill : List.of("Java", "Spring Boot", "SQL", "MySQL", "REST APIs", "Hibernate", "Docker", "Git", "JUnit")) {
            SkillDto s = new SkillDto();
            s.setName(skill);
            s.setProficiencyLevel("ADVANCED");
            profileService.addOrUpdateSkill(u.getId(), s);
        }

        EducationDto edu = new EducationDto();
        edu.setInstitution("University of Texas at Austin");
        edu.setDegree("Bachelor of Science");
        edu.setFieldOfStudy("Computer Science");
        edu.setStartDate(LocalDate.of(2018, 8, 15));
        edu.setEndDate(LocalDate.of(2022, 5, 15));
        edu.setGradeOrGpa("3.8 / 4.0");
        profileService.saveEducation(u.getId(), null, edu);

        ExperienceDto exp = new ExperienceDto();
        exp.setCompanyName("FinEdge Systems");
        exp.setJobTitle("Backend Software Engineer");
        exp.setLocation("Austin, TX");
        exp.setEmploymentType("FULL_TIME");
        exp.setStartDate(LocalDate.of(2022, 7, 1));
        exp.setCurrent(true);
        exp.setDescription("Built Spring Boot payment processing microservices backed by MySQL 8 and Redis.");
        exp.setAchievements("Reduced API p95 latency by 35% through SQL index optimization and Caffeine caching.");
        profileService.saveExperience(u.getId(), null, exp);

        log.info("Seeded demo job seeker account: {}", email);
    }

    private void seedSampleJobs(User admin) {
        if (jobRepository.count() > 0) return;

        Company apex = createCompany("Apex Cloud Systems (Sample)", "Cloud & SaaS", "San Francisco, CA", "500-1000");
        Company nexus = createCompany("Nexus FinTech Labs (Sample)", "FinTech", "Austin, TX", "200-500");
        Company neural = createCompany("NeuralWave AI (Sample)", "Artificial Intelligence", "New York, NY", "50-200");
        Company orbit = createCompany("Orbit Commerce Corp (Sample)", "E-Commerce", "Seattle, WA", "1000+");

        Long backendCat = categoryRepository.findBySlug("backend-engineering").map(JobCategory::getId).orElse(null);
        Long fullStackCat = categoryRepository.findBySlug("full-stack-development").map(JobCategory::getId).orElse(null);
        Long aiCat = categoryRepository.findBySlug("ai-machine-learning").map(JobCategory::getId).orElse(null);
        Long cloudCat = categoryRepository.findBySlug("cloud-devops").map(JobCategory::getId).orElse(null);

        createSampleJob(admin.getId(), apex.getId(), backendCat,
                "Senior Java & Spring Boot Developer",
                "Austin, TX", "HYBRID", "FULL_TIME", "MID", 2, 5,
                "Bachelor's degree in Computer Science or equivalent",
                new BigDecimal("115000"), new BigDecimal("150000"), true,
                "Design and maintain high-throughput REST APIs and event-driven microservices in Java 21 and Spring Boot.",
                "3+ years of Java, Spring Boot, Hibernate/JPA, MySQL/PostgreSQL, Docker, and automated JUnit testing.",
                List.of("Java", "Spring Boot", "SQL", "MySQL", "REST APIs", "Docker", "JUnit"),
                List.of("Kubernetes", "Kafka", "Redis"));

        createSampleJob(admin.getId(), nexus.getId(), backendCat,
                "Backend Platform Engineer (Java / Microservices)",
                "Remote", "REMOTE", "FULL_TIME", "MID", 2, 6,
                "Bachelor's degree in Computer Science or Software Engineering",
                new BigDecimal("110000"), new BigDecimal("140000"), true,
                "Build secure financial ledger services using Spring Security, JWT, Flyway migrations, and MySQL 8.",
                "Strong expertise in Java, Spring Boot, SQL optimization, REST APIs, and Git workflows.",
                List.of("Java", "Spring Boot", "Spring Security", "SQL", "REST APIs", "Flyway"),
                List.of("AWS", "CI/CD", "Mockito"));

        createSampleJob(admin.getId(), orbit.getId(), fullStackCat,
                "Full-Stack Software Engineer (Java + React)",
                "Seattle, WA", "HYBRID", "FULL_TIME", "MID", 2, 5,
                "Bachelor's degree in Computer Science",
                new BigDecimal("120000"), new BigDecimal("155000"), false,
                "Collaborate across backend Spring Boot APIs and modern React + Tailwind CSS customer dashboards.",
                "Experience with Java, Spring Boot, React, JavaScript, SQL, and RESTful integrations.",
                List.of("Java", "Spring Boot", "React", "JavaScript", "SQL", "REST APIs"),
                List.of("TypeScript", "Tailwind CSS", "Docker"));

        createSampleJob(admin.getId(), neural.getId(), aiCat,
                "AI & Python NLP Engineer",
                "New York, NY", "REMOTE", "FULL_TIME", "MID", 1, 4,
                "Bachelor's or Master's degree in CS, Data Science, or AI",
                new BigDecimal("125000"), new BigDecimal("165000"), true,
                "Develop document intelligence pipelines, semantic search, and LLM evaluation workflows.",
                "Strong Python, NLP, FastAPI, Machine Learning, SQL, and REST APIs.",
                List.of("Python", "NLP", "Machine Learning", "FastAPI", "SQL", "REST APIs"),
                List.of("PyTorch", "Docker", "OpenAI"));

        createSampleJob(admin.getId(), apex.getId(), cloudCat,
                "Junior Software Engineer (Backend & Cloud)",
                "Remote", "REMOTE", "FULL_TIME", "ENTRY", 0, 2,
                "Bachelor's degree in Computer Science or related field",
                new BigDecimal("85000"), new BigDecimal("108000"), false,
                "Join our core platform team building APIs, CI/CD pipelines, and containerized Java services.",
                "Foundational experience with Java or Python, SQL, Git, Docker, and REST APIs.",
                List.of("Java", "SQL", "Git", "REST APIs", "Docker"),
                List.of("Spring Boot", "AWS", "CI/CD"));

        createSampleJob(admin.getId(), nexus.getId(), backendCat,
                "Python Backend Developer",
                "Austin, TX", "ONSITE", "FULL_TIME", "MID", 2, 5,
                "Bachelor's degree in Computer Science",
                new BigDecimal("105000"), new BigDecimal("135000"), false,
                "Develop asynchronous data services and analytical REST APIs in Python, FastAPI, and PostgreSQL.",
                "Proficiency in Python, Django or FastAPI, PostgreSQL/SQL, Docker, and Git.",
                List.of("Python", "FastAPI", "SQL", "PostgreSQL", "Docker", "REST APIs"),
                List.of("Redis", "AWS", "CI/CD"));

        log.info("Seeded 6 SAMPLE_DEMO job listings for platform evaluation.");
    }

    private Company createCompany(String name, String industry, String hq, String size) {
        return companyRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            Company c = new Company();
            c.setName(name);
            c.setIndustry(industry);
            c.setHeadquarters(hq);
            c.setCompanySize(size);
            c.setVerified(true);
            c.setDescription("Sample demonstration company profile for testing CareerPulse AI.");
            return companyRepository.save(c);
        });
    }

    private void createSampleJob(Long adminId, Long companyId, Long categoryId,
                                 String title, String location, String remoteType, String empType,
                                 String expLevel, int minYears, int maxYears, String edu,
                                 BigDecimal salMin, BigDecimal salMax, boolean featured,
                                 String desc, String reqs, List<String> requiredSkills, List<String> preferredSkills) {
        SaveJobRequest req = new SaveJobRequest();
        req.setTitle(title);
        req.setCompanyId(companyId);
        req.setCategoryId(categoryId);
        req.setLocation(location);
        req.setRemoteType(remoteType);
        req.setEmploymentType(empType);
        req.setExperienceLevel(expLevel);
        req.setMinExperienceYears(minYears);
        req.setMaxExperienceYears(maxYears);
        req.setRequiredEducation(edu);
        req.setSalaryMin(salMin);
        req.setSalaryMax(salMax);
        req.setSalaryCurrency("USD");
        req.setFeatured(featured);
        req.setSourceType("SAMPLE_DEMO");
        req.setStatus("ACTIVE");
        req.setDescription(desc);
        req.setRequirements(reqs);
        req.setResponsibilities("Collaborate with product and engineering teams, write well-tested maintainable code, and participate in code reviews.");
        req.setRequiredSkills(requiredSkills);
        req.setPreferredSkills(preferredSkills);
        jobService.createOrUpdateJob(null, adminId, req);
    }
}
