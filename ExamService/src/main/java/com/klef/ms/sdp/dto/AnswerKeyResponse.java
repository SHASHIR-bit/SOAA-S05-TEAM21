package com.klef.ms.sdp.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AnswerKeyResponse
{
    private Long questionId;
    private String correctOption;
    private Integer marks;
}