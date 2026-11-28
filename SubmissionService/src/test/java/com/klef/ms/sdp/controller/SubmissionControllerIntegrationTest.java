package com.klef.ms.sdp.controller;

import java.time.LocalDateTime;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.klef.ms.sdp.dto.EvaluationResponseDto;
import com.klef.ms.sdp.dto.StartSubmissionRequest;
import com.klef.ms.sdp.entity.Submission;
import com.klef.ms.sdp.entity.SubmissionStatus;
import com.klef.ms.sdp.service.SubmissionService;

@ExtendWith(MockitoExtension.class)
class SubmissionControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private SubmissionService submissionService;

    @InjectMocks
    private SubmissionController submissionController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(submissionController).build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("POST /api/submissions/start should initialize submission attempt and return 201 Created")
    void startExam_shouldReturn201Created() throws Exception {
        StartSubmissionRequest request = new StartSubmissionRequest(101L, 202L);

        Submission submission = new Submission();
        submission.setId(1L);
        submission.setStudentId(101L);
        submission.setExamId(202L);
        submission.setStatus(SubmissionStatus.IN_PROGRESS);
        submission.setStartedAt(LocalDateTime.now());

        when(submissionService.startSubmission(any(Submission.class))).thenReturn(submission);

        mockMvc.perform(post("/api/submissions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.studentId").value(101))
                .andExpect(jsonPath("$.examId").value(202))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    @DisplayName("PUT /api/submissions/{id}/submit should mark submission as SUBMITTED and return 200 OK")
    void submitExam_shouldReturn200Ok() throws Exception {
        Submission submitted = new Submission();
        submitted.setId(10L);
        submitted.setStudentId(101L);
        submitted.setExamId(202L);
        submitted.setStatus(SubmissionStatus.SUBMITTED);
        submitted.setStartedAt(LocalDateTime.now().minusMinutes(20));
        submitted.setSubmittedAt(LocalDateTime.now());

        when(submissionService.submitExam(10L)).thenReturn(submitted);

        mockMvc.perform(put("/api/submissions/10/submit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    @DisplayName("GET /api/submissions/{id} should return submission details")
    void getSubmissionById_shouldReturnDetails() throws Exception {
        Submission sub = new Submission();
        sub.setId(5L);
        sub.setStudentId(88L);
        sub.setExamId(99L);
        sub.setStatus(SubmissionStatus.IN_PROGRESS);

        when(submissionService.getSubmissionById(5L)).thenReturn(sub);

        mockMvc.perform(get("/api/submissions/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.studentId").value(88))
                .andExpect(jsonPath("$.examId").value(99));
    }

    @Test
    @DisplayName("GET /api/submissions/{id}/evaluation should return evaluation via client contract")
    void getEvaluationForSubmission_shouldReturnEvaluation() throws Exception {
        EvaluationResponseDto evalDto = new EvaluationResponseDto(
                1L, 5L, 88L, 99L, 45.0, 50.0, "COMPLETED", LocalDateTime.now(), "Pass"
        );

        when(submissionService.getEvaluationBySubmissionId(5L)).thenReturn(evalDto);

        mockMvc.perform(get("/api/submissions/5/evaluation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.submissionId").value(5))
                .andExpect(jsonPath("$.totalScore").value(45.0))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
