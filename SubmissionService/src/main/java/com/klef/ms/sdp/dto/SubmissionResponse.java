package com.klef.ms.sdp.dto;

import java.time.LocalDateTime;
import com.klef.ms.sdp.entity.Submission;
import com.klef.ms.sdp.entity.SubmissionStatus;

public record SubmissionResponse(
    Long id,
    Long studentId,
    Long examId,
    SubmissionStatus status,
    LocalDateTime startedAt,
    LocalDateTime submittedAt
) {
    // Convenience factory method to map from the JPA entity
    public static SubmissionResponse fromEntity(Submission submission) {
        return new SubmissionResponse(
            submission.getId(),
            submission.getStudentId(),
            submission.getExamId(),
            submission.getStatus(),
            submission.getStartedAt(),
            submission.getSubmittedAt()
        );
    }
}