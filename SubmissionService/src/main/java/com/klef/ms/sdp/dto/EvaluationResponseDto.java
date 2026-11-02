package com.klef.ms.sdp.dto;

import java.time.LocalDateTime;

public record EvaluationResponseDto(
    Long id,
    Long submissionId,
    Long studentId,
    Long examId,
    Double totalScore,
    Double maxScore,
    String status,
    LocalDateTime evaluatedAt,
    String remarks
) {
}
