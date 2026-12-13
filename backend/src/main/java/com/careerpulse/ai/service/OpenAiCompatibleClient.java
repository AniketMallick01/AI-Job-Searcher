package com.careerpulse.ai.service;

import com.careerpulse.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiCompatibleClient {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestClient.Builder restClientBuilder;

    public OpenAiCompatibleClient(AppProperties appProperties,
                                  ObjectMapper objectMapper,
                                  RestClient.Builder restClientBuilder) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.restClientBuilder = restClientBuilder;
    }

    public record LlmResult(String content, int promptTokens, int completionTokens, int totalTokens, String model) {}

    public LlmResult chatCompletion(String systemPrompt, String userPrompt, boolean jsonMode) {
        if (!appProperties.getAi().isConfigured()) {
            throw new IllegalStateException("External AI API key is not configured.");
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMs = appProperties.getAi().getTimeoutSeconds() * 1000;
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);

        RestClient client = restClientBuilder
                .requestFactory(factory)
                .baseUrl(appProperties.getAi().getBaseUrl())
                .build();

        Map<String, Object> body = jsonMode
                ? Map.of(
                        "model", appProperties.getAi().getModel(),
                        "temperature", 0.2,
                        "response_format", Map.of("type", "json_object"),
                        "messages", List.of(
                                Map.of("role", "system", "content", systemPrompt),
                                Map.of("role", "user", "content", userPrompt)
                        )
                )
                : Map.of(
                        "model", appProperties.getAi().getModel(),
                        "temperature", 0.3,
                        "messages", List.of(
                                Map.of("role", "system", "content", systemPrompt),
                                Map.of("role", "user", "content", userPrompt)
                        )
                );

        String responseBody = client.post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + appProperties.getAi().getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            JsonNode usage = root.path("usage");
            int promptTokens = usage.path("prompt_tokens").asInt(0);
            int completionTokens = usage.path("completion_tokens").asInt(0);
            int totalTokens = usage.path("total_tokens").asInt(promptTokens + completionTokens);
            String model = root.path("model").asText(appProperties.getAi().getModel());
            return new LlmResult(content, promptTokens, completionTokens, totalTokens, model);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse LLM response: " + ex.getMessage(), ex);
        }
    }
}
