package com.careerpulse;

import com.careerpulse.auth.entity.Role;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.job.entity.Company;
import com.careerpulse.job.entity.Job;
import com.careerpulse.job.repository.CompanyRepository;
import com.careerpulse.job.repository.JobRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CareerPulseIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void endToEndSeekerWorkflowAndRbacProtection() throws Exception {
        // Seed a job in H2
        Company c = new Company();
        c.setName("Integration Corp");
        c.setVerified(true);
        c = companyRepository.save(c);

        Job job = new Job();
        job.setCompany(c);
        job.setTitle("Java Spring Boot Developer");
        job.setSlug("java-spring-boot-dev-test");
        job.setDescription("Build REST APIs with Java, Spring Boot, MySQL, and Docker.");
        job.setRequirements("Java, Spring Boot, SQL, REST APIs");
        job.setLocation("Remote");
        job.setRemoteType("REMOTE");
        job.setEmploymentType("FULL_TIME");
        job.setExperienceLevel("MID");
        job.setSalaryMin(new BigDecimal("110000"));
        job.setSalaryMax(new BigDecimal("140000"));
        job.setStatus("ACTIVE");
        job = jobRepository.save(job);

        // 1. Register a Job Seeker
        String registerJson = objectMapper.writeValueAsString(Map.of(
                "fullName", "Sam Rivera",
                "email", "sam.rivera@test.com",
                "password", "StrongPass@123"
        ));
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode regNode = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regNode.path("data").path("accessToken").asText();

        // 2. Verify RBAC blocks job seeker from Admin endpoints
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // 3. Upload a real PDF resume & verify automatic parsing
        byte[] pdfBytes = createSampleResumePdf();
        MockMultipartFile resumeFile = new MockMultipartFile(
                "file", "sam_resume.pdf", "application/pdf", pdfBytes);

        MvcResult uploadRes = mockMvc.perform(multipart("/api/resumes/upload")
                        .file(resumeFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.versionNumber").value(1))
                .andExpect(jsonPath("$.data.extractedData.skills").isArray())
                .andReturn();

        Long resumeId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 4. Sync extracted resume skills to profile
        mockMvc.perform(post("/api/resumes/" + resumeId + "/apply-to-profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // 5. Fetch AI Job Recommendations
        mockMvc.perform(get("/api/recommendations?refresh=true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].compatibilityScore").isNumber());

        // 6. Run ATS Compatibility Check & download PDF
        String atsReq = objectMapper.writeValueAsString(Map.of(
                "resumeId", resumeId,
                "jobId", job.getId(),
                "targetJobTitle", job.getTitle(),
                "jobDescriptionText", "Java Spring Boot MySQL REST APIs Docker"
        ));
        MvcResult atsRes = mockMvc.perform(post("/api/ats/analyze")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atsReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.overallScore").isNumber())
                .andReturn();

        Long reportId = objectMapper.readTree(atsRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        MvcResult pdfRes = mockMvc.perform(get("/api/ats/reports/" + reportId + "/pdf")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(pdfRes.getResponse().getContentAsByteArray().length).isGreaterThan(300);

        // 7. Track application & verify dashboard
        String appReq = objectMapper.writeValueAsString(Map.of(
                "jobId", job.getId(),
                "status", "APPLIED",
                "notes", "Submitted via CareerPulse AI"
        ));
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("APPLIED"));

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.appliedJobsCount").value(1));

        // 8. Admin account can access analytics
        User admin = new User();
        admin.setFullName("Test Admin");
        admin.setEmail("admin.test@careerpulse.ai");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass@123"));
        admin.setRole(Role.ADMIN);
        admin.setEmailVerified(true);
        admin.setEnabled(true);
        userRepository.save(admin);

        String adminLogin = objectMapper.writeValueAsString(Map.of(
                "email", "admin.test@careerpulse.ai",
                "password", "AdminPass@123"
        ));
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLogin))
                .andExpect(status().isOk())
                .andReturn();

        String adminToken = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalJobs").isNumber());
    }

    private byte[] createSampleResumePdf() throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
                cs.beginText();
                cs.setFont(font, 11);
                cs.setLeading(14.5f);
                cs.newLineAtOffset(50, 720);
                cs.showText("Sam Rivera");
                cs.newLine();
                cs.showText("sam.rivera@test.com | +1 555-987-6543");
                cs.newLine();
                cs.showText("EXPERIENCE");
                cs.newLine();
                cs.showText("- Engineered Java Spring Boot REST APIs and MySQL queries.");
                cs.newLine();
                cs.showText("EDUCATION");
                cs.newLine();
                cs.showText("Bachelor of Science in Computer Science");
                cs.newLine();
                cs.showText("SKILLS: Java, Spring Boot, SQL, MySQL, REST APIs, Git");
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
