package com.klef.ms.sdp.evaluation.service;

import java.util.List;

import com.klef.ms.sdp.evaluation.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.evaluation.entity.Evaluation;

public interface EvaluationService {

    Evaluation evaluateSubmission(EvaluateSubmissionRequest request);

    Evaluation getEvaluationById(Long id);

    Evaluation getEvaluationBySubmissionId(Long submissionId);

    List<Evaluation> getEvaluationsByStudentId(Long studentId);

    List<Evaluation> getEvaluationsByExamId(Long examId);
}