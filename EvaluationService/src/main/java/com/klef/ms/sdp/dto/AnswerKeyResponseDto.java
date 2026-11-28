package com.klef.ms.sdp.dto;

public record AnswerKeyResponseDto(
    Long questionId,
    String correctOption,
    Integer marks
) {}
