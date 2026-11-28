package com.klef.ms.sdp.controller;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.StudentAnswerDto;
import com.klef.ms.sdp.entity.Evaluation;
import com.klef.ms.sdp.entity.EvaluationStatus;
import com.klef.ms.sdp.service.EvaluationService;

@ExtendWith(MockitoExtension.class)
class EvaluationControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private EvaluationService evaluationService;

    @InjectMocks
    private EvaluationController evaluationController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(evaluationController).build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("POST /api/evaluations/auto should compute grades and return 201 Created")
    void autoEvaluateSubmission_shouldReturnCreated() throws Exception {
        AutoEvaluateRequest request = new AutoEvaluateRequest(
                10L, 101L, 202L,
                List.of(new StudentAnswerDto(1L, "A"), new StudentAnswerDto(2L, "B"))
        );

        Evaluation eval = new Evaluation(
                1L, 10L, 101L, 202L, 40.0, 40.0,
                EvaluationStatus.COMPLETED, LocalDateTime.now(), "Auto-graded: 2 correct, 0 incorrect"
        );

        when(evaluationService.autoEvaluateSubmission(any(AutoEvaluateRequest.class))).thenReturn(eval);

        mockMvc.perform(post("/api/evaluations/auto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.submissionId").value(10))
                .andExpect(jsonPath("$.totalScore").value(40.0))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    @DisplayName("GET /api/evaluations/{id} should return evaluation details")
    void getEvaluationById_shouldReturnDetails() throws Exception {
        Evaluation eval = new Evaluation(
                7L, 15L, 25L, 5L, 80.0, 100.0,
                EvaluationStatus.COMPLETED, LocalDateTime.now(), "Good"
        );

        when(evaluationService.getEvaluationById(7L)).thenReturn(eval);

        mockMvc.perform(get("/api/evaluations/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.totalScore").value(80.0));
    }

    @Test
    @DisplayName("GET /api/evaluations/submission/{submissionId} should return evaluation for submission")
    void getEvaluationBySubmissionId_shouldReturnDetails() throws Exception {
        Evaluation eval = new Evaluation(
                12L, 88L, 25L, 5L, 90.0, 100.0,
                EvaluationStatus.COMPLETED, LocalDateTime.now(), "Excellent"
        );

        when(evaluationService.getEvaluationBySubmissionId(88L)).thenReturn(eval);

        mockMvc.perform(get("/api/evaluations/submission/88"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.submissionId").value(88));
    }
}
