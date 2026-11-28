package com.klef.ms.sdp.dto;

import jakarta.validation.constraints.NotNull;

public record StudentAnswerDto(
    @NotNull(message = "Question ID is required")
    Long questionId,

    String selectedOption
) {}
