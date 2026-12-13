package com.careerpulse.ai;

import com.careerpulse.ai.dto.AiDtos.ImproveResumeRequest;
import com.careerpulse.ai.dto.AiDtos.ImproveResumeResponse;
import com.careerpulse.ai.dto.AiDtos.ParsedResumeResult;
import com.careerpulse.ai.service.NlpHeuristicEngine;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NlpHeuristicEngineTest {

    private final NlpHeuristicEngine engine = new NlpHeuristicEngine();

    @Test
    void parseResumeText_extractsContactSkillsAndRoles() {
        String sampleResume = """
                Jordan Taylor
                Austin, TX
                jordan.taylor@example.com | +1 555-234-5678

                SUMMARY
                Backend Engineer experienced in Java, Spring Boot, MySQL, and REST APIs.

                EXPERIENCE
                Senior Software Engineer - CloudScale Corp (2022 - Present)
                • Built Spring Boot microservices with Docker and PostgreSQL.

                EDUCATION
                Bachelor of Science in Computer Science, State University

                SKILLS
                Java, Spring Boot, SQL, MySQL, REST APIs, Docker, JUnit, Git
                """;

        ParsedResumeResult parsed = engine.parseResumeText(sampleResume);

        assertThat(parsed.candidateName()).isEqualTo("Jordan Taylor");
        assertThat(parsed.email()).isEqualTo("jordan.taylor@example.com");
        assertThat(parsed.skills()).contains("Java", "Spring Boot", "SQL", "MySQL", "REST APIs", "Docker", "JUnit");
        assertThat(parsed.suggestedRoles()).contains("Java Developer", "Backend Developer");
        assertThat(parsed.confidenceScore()).isGreaterThanOrEqualTo(75);
    }

    @Test
    void improveGrounded_transformsPassiveLanguageWithoutFabricating() {
        ImproveResumeRequest req = new ImproveResumeRequest();
        req.setActionType("EXPERIENCE_BULLETS");
        req.setTargetJobTitle("Java Developer");
        req.setSourceText("Responsible for building Spring Boot REST APIs for order processing.");
        req.setTargetJobDescription("Looking for Java, Spring Boot, REST APIs, and Kubernetes.");
        req.setCandidateSkills(List.of("Java", "Spring Boot", "REST APIs"));

        ImproveResumeResponse res = engine.improveGrounded(req);

        assertThat(res.fallbackUsed()).isTrue();
        assertThat(res.improvedText()).contains("Spring Boot");
        assertThat(res.recommendedKeywordsToWeave()).contains("Java", "Spring Boot", "REST APIs");
        assertThat(res.recommendedKeywordsToWeave()).doesNotContain("Kubernetes");
        assertThat(res.groundingNotice()).contains("verified facts");
    }
}
