package com.klef.ms.sdp.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class QuestionResponse
{
    private Long questionId;
    private Long examId;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private Integer marks;
}