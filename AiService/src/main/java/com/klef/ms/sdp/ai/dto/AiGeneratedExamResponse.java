package com.klef.ms.sdp.ai.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiGeneratedExamResponse {
    private Long examId; // Non-null if persisted to ExamService
    private String title;
    private String description;
    private Integer duration;
    private Integer totalMarks;
    private List<AiGeneratedQuestionDto> questions;
    private String status; // "GENERATED", "SAVED_TO_EXAM_SERVICE", "FAILED"
    private String message;
}
