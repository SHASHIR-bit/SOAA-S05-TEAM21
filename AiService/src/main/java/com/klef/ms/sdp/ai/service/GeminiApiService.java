package com.klef.ms.sdp.ai.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.klef.ms.sdp.ai.dto.AiGenerateExamRequest;
import com.klef.ms.sdp.ai.dto.AiGeneratedExamResponse;
import com.klef.ms.sdp.ai.dto.AiGeneratedQuestionDto;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class GeminiApiService {

    @Value("${gemini.api.key:}")
    private String configuredApiKey;

    @Value("${gemini.api.model:gemini-flash-latest}")
    private String defaultModel;

    @Value("${gemini.api.fallback-model:gemini-flash-lite-latest}")
    private String fallbackModel;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String baseUrl;

    // a hung model must fail fast so the fallback model gets a turn (nginx gives up after 120 s)
    private final RestTemplate restTemplate = createRestTemplate();

    private static RestTemplate createRestTemplate() {
        org.springframework.http.client.SimpleClientHttpRequestFactory factory =
                new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(java.time.Duration.ofSeconds(10));
        factory.setReadTimeout(java.time.Duration.ofSeconds(45));
        return new RestTemplate(factory);
    }
    private final ObjectMapper objectMapper = new ObjectMapper();

    public boolean isApiKeyConfigured() {
        return configuredApiKey != null && !configuredApiKey.trim().isEmpty();
    }

    public AiGeneratedExamResponse generateExamContent(AiGenerateExamRequest request) {
        String apiKey = this.configuredApiKey; // server-side key only; callers never supply one

        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Gemini API key is not configured. Set GEMINI_API_KEY or add it to AiService/.env, then restart AiService."
            );
        }

        String difficulty = (request.getDifficulty() != null && !request.getDifficulty().isBlank())
                ? request.getDifficulty()
                : "Medium";
        int duration = (request.getDurationMinutes() != null && request.getDurationMinutes() > 0)
                ? request.getDurationMinutes()
                : 30;
        int totalMarks = (request.getTotalMarks() != null && request.getTotalMarks() > 0)
                ? request.getTotalMarks()
                : (request.getNumberOfQuestions() * 10);
        int marksPerQuestion = Math.max(1, totalMarks / request.getNumberOfQuestions());

        String prompt = buildPrompt(request.getTopic(), request.getNumberOfQuestions(), difficulty, duration, totalMarks, marksPerQuestion);

        Map<String, Object> requestPayload = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-goog-api-key", apiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestPayload, headers);

        String responseBody = null;
        try {
            String primaryUrl = String.format("%s/%s:generateContent", baseUrl, defaultModel);
            ResponseEntity<String> response = restTemplate.exchange(primaryUrl, HttpMethod.POST, entity, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                responseBody = response.getBody();
            }
        } catch (Exception e) {
            log.warn("Primary Gemini model '{}' failed or overloaded: {}. Retrying with fallback model '{}'...",
                    defaultModel, e.getMessage(), fallbackModel);
        }

        if (responseBody == null) {
            try {
                String fallbackUrl = String.format("%s/%s:generateContent", baseUrl, fallbackModel);
                ResponseEntity<String> fbResponse = restTemplate.exchange(fallbackUrl, HttpMethod.POST, entity, String.class);
                if (fbResponse.getStatusCode().is2xxSuccessful() && fbResponse.getBody() != null) {
                    responseBody = fbResponse.getBody();
                } else {
                    throw new RuntimeException("Fallback model returned status: " + fbResponse.getStatusCode());
                }
            } catch (Exception e) {
                log.error("Both primary and fallback Gemini models failed", e);
                throw new RuntimeException("Gemini generation failed: " + e.getMessage(), e);
            }
        }

        return parseGeminiResponse(responseBody, request.getTopic(), duration, totalMarks);
    }

    private String buildPrompt(String topic, int questionCount, String difficulty, int duration, int totalMarks, int marksPerQuestion) {
        return """
            You are an expert academic examiner and professor.
            Generate a comprehensive multiple-choice examination on the topic: "%s".

            Specifications:
            - Number of Questions: %d
            - Difficulty Level: %s
            - Total Marks: %d
            - Exam Duration: %d minutes
            - Default marks per question: %d

            You MUST respond ONLY with valid JSON matching this exact structure:
            {
              "title": "%s Examination",
              "description": "Comprehensive assessment covering %s at %s level",
              "duration": %d,
              "totalMarks": %d,
              "questions": [
                {
                  "questionText": "Clear, concise question statement?",
                  "optionA": "First realistic option",
                  "optionB": "Second realistic option",
                  "optionC": "Third realistic option",
                  "optionD": "Fourth realistic option",
                  "correctOption": "A",
                  "marks": %d
                }
              ]
            }

            Rules:
            1. "correctOption" MUST be strictly one of: "A", "B", "C", or "D".
            2. Every question must have 4 distinct, plausible options.
            3. Ensure the sum of question marks equals or approximates %d.
            4. Output pure JSON without markdown code fences or conversational text.
            """.formatted(
                topic, questionCount, difficulty, totalMarks, duration, marksPerQuestion,
                topic, topic, difficulty, duration, totalMarks, marksPerQuestion, totalMarks
        );
    }

    public AiGeneratedExamResponse parseGeminiResponse(String responseBody, String topic, int duration, int totalMarks) {
        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode candidate = rootNode.path("candidates").path(0);

            StringBuilder sb = new StringBuilder();
            JsonNode parts = candidate.path("content").path("parts");
            if (parts.isArray()) {
                for (JsonNode part : parts) {
                    if (part.has("text") && !part.path("thought").asBoolean(false)) {
                        sb.append(part.path("text").asText());
                    }
                }
            }
            String rawJsonText = sb.toString();
            if (rawJsonText.isEmpty() && parts.size() > 0) {
                rawJsonText = parts.path(0).path("text").asText();
            }

            String cleanJson = stripMarkdownFences(rawJsonText);
            JsonNode examJson = objectMapper.readTree(cleanJson);
            if (examJson.isArray() && examJson.size() > 0) {
                examJson = examJson.get(0);
            }

            String title = examJson.path("title").asText(topic + " Examination");
            String description = examJson.path("description").asText("Generated exam for " + topic);
            int parsedDuration = examJson.path("duration").asInt(duration);
            int parsedTotalMarks = examJson.path("totalMarks").asInt(totalMarks);

            List<AiGeneratedQuestionDto> questions = new ArrayList<>();
            JsonNode questionsNode = examJson.path("questions");

            if (questionsNode.isArray()) {
                for (JsonNode q : questionsNode) {
                    String correct = q.path("correctOption").asText("A").trim().toUpperCase();
                    if (correct.startsWith("OPTION")) {
                        correct = correct.replace("OPTION", "").trim();
                    }
                    if (correct.length() > 1) {
                        correct = correct.substring(0, 1);
                    }
                    if (!correct.matches("^[A-D]$")) {
                        correct = "A";
                    }

                    questions.add(AiGeneratedQuestionDto.builder()
                            .questionText(q.path("questionText").asText("Question"))
                            .optionA(q.path("optionA").asText("Option A"))
                            .optionB(q.path("optionB").asText("Option B"))
                            .optionC(q.path("optionC").asText("Option C"))
                            .optionD(q.path("optionD").asText("Option D"))
                            .correctOption(correct)
                            .marks(q.path("marks").asInt(10))
                            .build());
                }
            }

            return AiGeneratedExamResponse.builder()
                    .title(title)
                    .description(description)
                    .duration(parsedDuration)
                    .totalMarks(parsedTotalMarks)
                    .questions(questions)
                    .status("GENERATED")
                    .message("Exam generated successfully via Gemini AI (" + questions.size() + " questions)")
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse Gemini JSON output: {}", responseBody, e);
            throw new RuntimeException("Failed to parse Gemini output: " + e.getMessage(), e);
        }
    }

    private String stripMarkdownFences(String text) {
        if (text == null) return "{}";
        String trimmed = text.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7);
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3);
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3);
        }
        return trimmed.trim();
    }
}
