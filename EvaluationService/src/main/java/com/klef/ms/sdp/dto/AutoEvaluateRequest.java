package com.klef.ms.sdp.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AutoEvaluateRequest(
    @NotNull(message = "Submission ID is required")
    @Positive(message = "Submission ID must be positive")
    Long submissionId,

    @NotNull(message = "Student ID is required")
    @Positive(message = "Student ID must be positive")
    Long studentId,

    @NotNull(message = "Exam ID is required")
    @Positive(message = "Exam ID must be positive")
    Long examId,

    @Valid
    List<StudentAnswerDto> answers
) {}
