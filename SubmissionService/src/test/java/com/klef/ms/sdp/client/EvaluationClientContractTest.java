package com.klef.ms.sdp.client;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.klef.ms.sdp.dto.EvaluationResponseDto;

class EvaluationClientContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    @DisplayName("EvaluationResponseDto contract should correctly deserialize EvaluationService JSON response")
    void evaluationResponseDto_shouldDeserializeEvaluationServicePayload() throws Exception {
        String jsonPayload = """
            {
                "id": 101,
                "submissionId": 50,
                "studentId": 25,
                "examId": 12,
                "totalScore": 85.5,
                "maxScore": 100.0,
                "status": "COMPLETED",
                "evaluatedAt": "2026-11-28T20:00:00",
                "remarks": "Auto-graded: 4 correct, 1 incorrect"
            }
            """;

        EvaluationResponseDto dto = objectMapper.readValue(jsonPayload, EvaluationResponseDto.class);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(101L);
        assertThat(dto.submissionId()).isEqualTo(50L);
        assertThat(dto.studentId()).isEqualTo(25L);
        assertThat(dto.examId()).isEqualTo(12L);
        assertThat(dto.totalScore()).isEqualTo(85.5);
        assertThat(dto.maxScore()).isEqualTo(100.0);
        assertThat(dto.status()).isEqualTo("COMPLETED");
        assertThat(dto.evaluatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 28, 20, 0, 0));
        assertThat(dto.remarks()).isEqualTo("Auto-graded: 4 correct, 1 incorrect");
    }
}
