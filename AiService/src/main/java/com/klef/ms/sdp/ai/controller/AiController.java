package com.klef.ms.sdp.ai.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.ms.sdp.ai.dto.AiGenerateExamRequest;
import com.klef.ms.sdp.ai.dto.AiGeneratedExamResponse;
import com.klef.ms.sdp.ai.service.AiExamGeneratorService;
import com.klef.ms.sdp.ai.service.GeminiApiService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Validated
@Slf4j
public class AiController {

    private final AiExamGeneratorService generatorService;
    private final GeminiApiService geminiApiService;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "AI Exam Generation Service",
                "status", "UP",
                "apiKeyConfigured", geminiApiService.isApiKeyConfigured()
        ));
    }

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/generate-exam")
    public ResponseEntity<AiGeneratedExamResponse> generateExam(@Valid @RequestBody AiGenerateExamRequest request) {
        log.info("Received AI exam generation request for topic: {}", request.getTopic());
        AiGeneratedExamResponse response = generatorService.generateExam(request);

        HttpStatus status = "SAVED_TO_EXAM_SERVICE".equals(response.getStatus())
                ? HttpStatus.CREATED
                : HttpStatus.OK;

        return new ResponseEntity<>(response, status);
    }

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/preview")
    public ResponseEntity<AiGeneratedExamResponse> previewExam(@Valid @RequestBody AiGenerateExamRequest request) {
        request.setAutoPublish(false);
        AiGeneratedExamResponse response = generatorService.generateExam(request);
        return ResponseEntity.ok(response);
    }
}
