package com.klef.ms.sdp.submission.service;

import java.util.List;
import com.klef.ms.sdp.submission.entity.Submission;

public interface SubmissionService {

    Submission startSubmission(Submission submission);

    Submission submitExam(Long submissionId);

    Submission getSubmissionById(Long id);

    List<Submission> getSubmissionsByStudent(Long studentId);

    List<Submission> getSubmissionsByExam(Long examId);
}