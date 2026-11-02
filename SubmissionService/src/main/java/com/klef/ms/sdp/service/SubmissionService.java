package com.klef.ms.sdp.service;

import java.util.List;
import com.klef.ms.sdp.dto.EvaluationResponseDto;
import com.klef.ms.sdp.entity.Submission;

public interface SubmissionService {

    Submission startSubmission(Submission submission);

    Submission submitExam(Long submissionId);

    Submission getSubmissionById(Long id);

    List<Submission> getSubmissionsByStudent(Long studentId);

    List<Submission> getSubmissionsByExam(Long examId);

    EvaluationResponseDto getEvaluationBySubmissionId(Long submissionId);
}
