package com.klef.ms.sdp.submission.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StartSubmissionRequest(
    @NotNull(message = "Student ID is required")
    @Positive(message = "Student ID must be a valid positive identifier")
    Long studentId,

    @NotNull(message = "Exam ID is required")
    @Positive(message = "Exam ID must be a valid positive identifier")
    Long examId
) {}