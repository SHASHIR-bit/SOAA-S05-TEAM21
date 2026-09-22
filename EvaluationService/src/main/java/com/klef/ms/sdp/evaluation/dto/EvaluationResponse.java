package com.klef.ms.sdp.evaluation.dto;

import java.time.LocalDateTime;

import com.klef.ms.sdp.evaluation.entity.Evaluation;
import com.klef.ms.sdp.evaluation.entity.EvaluationStatus;

public record EvaluationResponse(
    Long id,
    Long submissionId,
    Long studentId,
    Long examId,
    Double totalScore,
    Double maxScore,
    EvaluationStatus status,
    LocalDateTime evaluatedAt,
    String remarks
) {
    public static EvaluationResponse fromEntity(Evaluation evaluation) {
        return new EvaluationResponse(
            evaluation.getId(),
            evaluation.getSubmissionId(),
            evaluation.getStudentId(),
            evaluation.getExamId(),
            evaluation.getTotalScore(),
            evaluation.getMaxScore(),
            evaluation.getStatus(),
            evaluation.getEvaluatedAt(),
            evaluation.getRemarks()
        );
    }
}