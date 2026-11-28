package com.klef.ms.sdp.ai.controller;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klef.ms.sdp.ai.dto.AiGenerateExamRequest;
import com.klef.ms.sdp.ai.dto.AiGeneratedExamResponse;
import com.klef.ms.sdp.ai.dto.AiGeneratedQuestionDto;
import com.klef.ms.sdp.ai.service.AiExamGeneratorService;
import com.klef.ms.sdp.ai.service.GeminiApiService;

@ExtendWith(MockitoExtension.class)
class AiControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private AiExamGeneratorService generatorService;

    @Mock
    private GeminiApiService geminiApiService;

    @InjectMocks
    private AiController aiController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(aiController).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("GET /api/ai/health should return UP status")
    void health_shouldReturnUp() throws Exception {
        when(geminiApiService.isApiKeyConfigured()).thenReturn(true);

        mockMvc.perform(get("/api/ai/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.apiKeyConfigured").value(true));
    }

    @Test
    @DisplayName("POST /api/ai/generate-exam should return generated exam response")
    void generateExam_shouldReturnResponse() throws Exception {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("Microservices")
                .numberOfQuestions(2)
                .autoPublish(true)
                .build();

        AiGeneratedExamResponse response = AiGeneratedExamResponse.builder()
                .examId(55L)
                .title("Microservices Exam")
                .description("Assessment")
                .status("SAVED_TO_EXAM_SERVICE")
                .questions(List.of(
                        AiGeneratedQuestionDto.builder().questionText("Q1?").correctOption("A").marks(10).build()
                ))
                .build();

        when(generatorService.generateExam(any(AiGenerateExamRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/ai/generate-exam")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.examId").value(55))
                .andExpect(jsonPath("$.title").value("Microservices Exam"))
                .andExpect(jsonPath("$.status").value("SAVED_TO_EXAM_SERVICE"));
    }

    @Test
    @DisplayName("POST /api/ai/preview should return preview without examId")
    void previewExam_shouldReturnPreview() throws Exception {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("Algorithms")
                .numberOfQuestions(3)
                .build();

        AiGeneratedExamResponse response = AiGeneratedExamResponse.builder()
                .title("Algorithms Exam")
                .status("GENERATED")
                .build();

        when(generatorService.generateExam(any(AiGenerateExamRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/ai/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Algorithms Exam"))
                .andExpect(jsonPath("$.status").value("GENERATED"));
    }
}
