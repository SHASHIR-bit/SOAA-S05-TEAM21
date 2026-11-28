package com.klef.ms.sdp.service;

import java.util.List;

import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.entity.Evaluation;

public interface EvaluationService {

    Evaluation evaluateSubmission(EvaluateSubmissionRequest request);

    Evaluation autoEvaluateSubmission(AutoEvaluateRequest request);

    Evaluation getEvaluationById(Long id);

    Evaluation getEvaluationBySubmissionId(Long submissionId);

    List<Evaluation> getEvaluationsByStudentId(Long studentId);

    List<Evaluation> getEvaluationsByExamId(Long examId);
}