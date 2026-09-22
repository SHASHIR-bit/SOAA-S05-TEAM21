package com.klef.ms.sdp.evaluation.dto;

import java.time.LocalDateTime;

public record SubmissionResponseDto(
    Long id,
    Long studentId,
    Long examId,
    String status,
    LocalDateTime startedAt,
    LocalDateTime submittedAt
) {}