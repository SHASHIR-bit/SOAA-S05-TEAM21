package com.klef.ms.sdp.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiGenerateExamRequest {

    @NotBlank(message = "Topic or subject is required")
    private String topic;

    @Min(value = 1, message = "Number of questions must be at least 1")
    @Max(value = 50, message = "Number of questions cannot exceed 50")
    @NotNull(message = "Number of questions is required")
    private Integer numberOfQuestions;

    private String difficulty; // Easy, Medium, Hard (default Medium)

    @Positive(message = "Duration must be positive")
    private Integer durationMinutes; // default 30

    @Positive(message = "Total marks must be positive")
    private Integer totalMarks; // default 100

    private String apiKey; // Optional: user provided Gemini API key override

    private boolean autoPublish; // If true, saves to ExamService immediately

    private Long createdBy; // Instructor/Admin ID creating the exam
}
