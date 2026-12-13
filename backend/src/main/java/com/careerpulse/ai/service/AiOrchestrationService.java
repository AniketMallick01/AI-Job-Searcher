package com.careerpulse.ai.service;

import com.careerpulse.ai.dto.AiDtos.*;
import com.careerpulse.ai.entity.AiUsageLog;
import com.careerpulse.ai.repository.AiUsageLogRepository;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AiOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(AiOrchestrationService.class);

    private final AppProperties appProperties;
    private final OpenAiCompatibleClient llmClient;
    private final NlpHeuristicEngine heuristicEngine;
    private final AiUsageLogRepository usageLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public AiOrchestrationService(AppProperties appProperties,
                                  OpenAiCompatibleClient llmClient,
                                  NlpHeuristicEngine heuristicEngine,
                                  AiUsageLogRepository usageLogRepository,
                                  UserRepository userRepository,
                                  ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.llmClient = llmClient;
        this.heuristicEngine = heuristicEngine;
        this.usageLogRepository = usageLogRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    public boolean isExternalAiActive() {
        return appProperties.getAi().isConfigured();
    }

    public ParsedResumeResult parseResume(Long userId, String rawText) {
        long start = System.currentTimeMillis();
        if (appProperties.getAi().isConfigured()) {
            try {
                String systemPrompt = """
                        You are an accurate Resume Parser. Extract ONLY information explicitly present in the resume text.
                        Never invent employers, degrees, dates, or skills. Return valid JSON with fields:
                        candidateName (string), email (string), phone (string), location (string), summary (string),
                        skills (string[]), softSkills (string[]),
                        education (array of {institution, degree, fieldOfStudy, period, grade}),
                        experience (array of {company, title, period, description}),
                        projects (array of {title, techStack, description}),
                        certifications (string[]), suggestedRoles (string[]).
                        """;
                String clipped = rawText.length() > 14000 ? rawText.substring(0, 14000) : rawText;
                OpenAiCompatibleClient.LlmResult llm = llmClient.chatCompletion(systemPrompt, clipped, true);
                ParsedResumeResult parsed = mapJsonToParsedResume(llm.content(), llm.model());
                logUsage(userId, "RESUME_PARSE", "OPENAI", llm.model(), llm.promptTokens(), llm.completionTokens(),
                        llm.totalTokens(), System.currentTimeMillis() - start, true, false, null);
                return parsed;
            } catch (Exception ex) {
                log.warn("LLM resume parse failed, falling back to NLP engine: {}", ex.getMessage());
                logUsage(userId, "RESUME_PARSE", "HEURISTIC_NLP", "local-nlp", 0, 0, 0,
                        System.currentTimeMillis() - start, true, true, truncate(ex.getMessage()));
            }
        } else {
            logUsage(userId, "RESUME_PARSE", "HEURISTIC_NLP", "local-nlp", 0, 0, 0,
                    System.currentTimeMillis() - start, true, true, "API key not configured");
        }
        return heuristicEngine.parseResumeText(rawText);
    }

    public ImproveResumeResponse improveResume(Long userId, ImproveResumeRequest req) {
        long start = System.currentTimeMillis();
        if (appProperties.getAi().isConfigured()) {
            try {
                String systemPrompt = """
                        You are an ethical Career Coach and Resume Editor.
                        Improve clarity, impact, and ATS alignment ONLY using facts provided by the user.
                        STRICT RULE: NEVER fabricate qualifications, employment history, companies, titles, certifications, or fake metrics.
                        If quantifiable metrics would strengthen a bullet, suggest a placeholder like [X%] instead of inventing numbers.
                        Return valid JSON with fields:
                        improvedText (string), bulletSuggestions (string[]), recommendedKeywordsToWeave (string[]), grammarAndReadabilityNotes (string[]).
                        """;
                String userPrompt = "Action: " + req.getActionType()
                        + "\nTarget Job Title: " + safe(req.getTargetJobTitle())
                        + "\nTarget Job Description: " + safe(req.getTargetJobDescription())
                        + "\nCandidate Verified Skills: " + (req.getCandidateSkills() == null ? "[]" : req.getCandidateSkills())
                        + "\nSource Text to Improve:\n" + req.getSourceText();

                OpenAiCompatibleClient.LlmResult llm = llmClient.chatCompletion(systemPrompt, userPrompt, true);
                JsonNode node = objectMapper.readTree(llm.content());
                ImproveResumeResponse response = new ImproveResumeResponse(
                        req.getActionType(),
                        node.path("improvedText").asText(""),
                        readStringArray(node.path("bulletSuggestions")),
                        readStringArray(node.path("recommendedKeywordsToWeave")),
                        readStringArray(node.path("grammarAndReadabilityNotes")),
                        "Generated by AI based strictly on your provided facts. Review and approve before applying.",
                        "OPENAI:" + llm.model(),
                        false
                );
                logUsage(userId, "RESUME_IMPROVE", "OPENAI", llm.model(), llm.promptTokens(), llm.completionTokens(),
                        llm.totalTokens(), System.currentTimeMillis() - start, true, false, null);
                return response;
            } catch (Exception ex) {
                log.warn("LLM resume improvement failed, using heuristic fallback: {}", ex.getMessage());
                logUsage(userId, "RESUME_IMPROVE", "HEURISTIC_NLP", "local-nlp", 0, 0, 0,
                        System.currentTimeMillis() - start, true, true, truncate(ex.getMessage()));
            }
        } else {
            logUsage(userId, "RESUME_IMPROVE", "HEURISTIC_NLP", "local-nlp", 0, 0, 0,
                    System.currentTimeMillis() - start, true, true, "API key not configured");
        }
        return heuristicEngine.improveGrounded(req);
    }

    public void recordNonLlmUsage(Long userId, String feature, long latencyMs) {
        logUsage(userId, feature, "HEURISTIC_NLP", "local-nlp", 0, 0, 0, latencyMs, true, !isExternalAiActive(), null);
    }

    private ParsedResumeResult mapJsonToParsedResume(String json, String model) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        List<ParsedEducation> edu = new ArrayList<>();
        for (JsonNode n : root.path("education")) {
            edu.add(new ParsedEducation(
                    n.path("institution").asText(null),
                    n.path("degree").asText(null),
                    n.path("fieldOfStudy").asText(null),
                    n.path("period").asText(null),
                    n.path("grade").asText(null)
            ));
        }
        List<ParsedExperience> exp = new ArrayList<>();
        for (JsonNode n : root.path("experience")) {
            exp.add(new ParsedExperience(
                    n.path("company").asText(null),
                    n.path("title").asText(null),
                    n.path("period").asText(null),
                    n.path("description").asText(null)
            ));
        }
        List<ParsedProject> proj = new ArrayList<>();
        for (JsonNode n : root.path("projects")) {
            proj.add(new ParsedProject(
                    n.path("title").asText(null),
                    n.path("techStack").asText(null),
                    n.path("description").asText(null)
            ));
        }
        return new ParsedResumeResult(
                root.path("candidateName").asText(null),
                root.path("email").asText(null),
                root.path("phone").asText(null),
                root.path("location").asText(null),
                root.path("summary").asText(null),
                readStringArray(root.path("skills")),
                readStringArray(root.path("softSkills")),
                edu,
                exp,
                proj,
                readStringArray(root.path("certifications")),
                readStringArray(root.path("suggestedRoles")),
                "OPENAI:" + model,
                92
        );
    }

    private List<String> readStringArray(JsonNode arrayNode) {
        List<String> list = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                String val = item.asText("").trim();
                if (!val.isBlank()) list.add(val);
            }
        }
        return list;
    }

    private void logUsage(Long userId, String feature, String provider, String model,
                          int promptTokens, int completionTokens, int totalTokens,
                          long latencyMs, boolean success, boolean fallbackUsed, String errorMessage) {
        try {
            AiUsageLog entry = new AiUsageLog();
            if (userId != null) {
                User user = userRepository.findById(userId).orElse(null);
                entry.setUser(user);
            }
            entry.setFeature(feature);
            entry.setProvider(provider);
            entry.setModel(model);
            entry.setPromptTokens(promptTokens);
            entry.setCompletionTokens(completionTokens);
            entry.setTotalTokens(totalTokens);
            entry.setLatencyMs(latencyMs);
            entry.setSuccess(success);
            entry.setFallbackUsed(fallbackUsed);
            entry.setErrorMessage(errorMessage);
            usageLogRepository.save(entry);
        } catch (Exception ex) {
            log.debug("Unable to persist AI usage log: {}", ex.getMessage());
        }
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private String truncate(String s) {
        if (s == null) return null;
        return s.length() > 480 ? s.substring(0, 480) : s;
    }
}
