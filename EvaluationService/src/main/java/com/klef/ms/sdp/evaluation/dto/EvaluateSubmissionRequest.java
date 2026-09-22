package com.klef.ms.sdp.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EvaluateSubmissionRequest(
    @NotNull(message = "Submission ID is required")
    @Positive(message = "Submission ID must be positive")
    Long submissionId,

    @NotNull(message = "Student ID is required")
    @Positive(message = "Student ID must be positive")
    Long studentId,

    @NotNull(message = "Exam ID is required")
    @Positive(message = "Exam ID must be positive")
    Long examId,

    @NotNull(message = "Total score is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Total score cannot be negative")
    Double totalScore,

    @NotNull(message = "Max score is required")
    @DecimalMin(value = "1.0", inclusive = true, message = "Max score must be at least 1.0")
    Double maxScore,

    String remarks
) {}