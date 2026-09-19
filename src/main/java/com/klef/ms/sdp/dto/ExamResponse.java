package com.klef.ms.sdp.dto;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExamResponse
{
    private Long examId;
    private String title;
    private String description;
    private Integer duration;
    private Integer totalMarks;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private Long createdBy;
}