package com.klef.ms.sdp.client;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.klef.ms.sdp.dto.AnswerKeyResponseDto;

class ExamClientContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("AnswerKeyResponseDto contract should correctly deserialize ExamService answer key JSON payload")
    void answerKeyResponseDto_shouldDeserializeExamServicePayload() throws Exception {
        String examServiceJson = """
            [
                {
                    "questionId": 101,
                    "correctOption": "A",
                    "marks": 25
                },
                {
                    "questionId": 102,
                    "correctOption": "C",
                    "marks": 25
                }
            ]
            """;

        List<AnswerKeyResponseDto> dtoList = objectMapper.readValue(
                examServiceJson,
                new TypeReference<List<AnswerKeyResponseDto>>() {}
        );

        assertThat(dtoList).hasSize(2);
        assertThat(dtoList.get(0).questionId()).isEqualTo(101L);
        assertThat(dtoList.get(0).correctOption()).isEqualTo("A");
        assertThat(dtoList.get(0).marks()).isEqualTo(25);
        assertThat(dtoList.get(1).questionId()).isEqualTo(102L);
        assertThat(dtoList.get(1).correctOption()).isEqualTo("C");
        assertThat(dtoList.get(1).marks()).isEqualTo(25);
    }
}
