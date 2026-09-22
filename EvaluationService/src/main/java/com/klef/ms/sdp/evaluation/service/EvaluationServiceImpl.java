package com.klef.ms.sdp.evaluation.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.ms.sdp.evaluation.client.SubmissionClient;
import com.klef.ms.sdp.evaluation.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.evaluation.dto.SubmissionResponseDto;
import com.klef.ms.sdp.evaluation.entity.Evaluation;
import com.klef.ms.sdp.evaluation.entity.EvaluationStatus;
import com.klef.ms.sdp.evaluation.exception.ResourceNotFoundException;
import com.klef.ms.sdp.evaluation.repository.EvaluationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final SubmissionClient submissionClient;

    @Override
    @Transactional
    public Evaluation evaluateSubmission(EvaluateSubmissionRequest request) {
        // 1. Cross-service validation: Verify submission exists in SubmissionService via Feign
        try {
            SubmissionResponseDto submission = submissionClient.getSubmissionById(request.submissionId());
            if (submission == null) {
                throw new ResourceNotFoundException("Submission ID " + request.submissionId() + " does not exist.");
            }
        } catch (Exception e) {
            throw new ResourceNotFoundException("Failed to verify submission with SubmissionService: " + e.getMessage());
        }

        // 2. Proceed with evaluation creation/update
        Evaluation evaluation = evaluationRepository.findBySubmissionId(request.submissionId())
                .orElse(new Evaluation());

        evaluation.setSubmissionId(request.submissionId());
        evaluation.setStudentId(request.studentId());
        evaluation.setExamId(request.examId());
        evaluation.setTotalScore(request.totalScore());
        evaluation.setMaxScore(request.maxScore());
        evaluation.setStatus(EvaluationStatus.COMPLETED);
        evaluation.setEvaluatedAt(LocalDateTime.now());
        evaluation.setRemarks(request.remarks() != null ? request.remarks() : "Evaluation completed successfully");

        return evaluationRepository.save(evaluation);
    }

    @Override
    @Transactional(readOnly = true)
    public Evaluation getEvaluationById(Long id) {
        return evaluationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Evaluation getEvaluationBySubmissionId(Long submissionId) {
        return evaluationRepository.findBySubmissionId(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found for submission id: " + submissionId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Evaluation> getEvaluationsByStudentId(Long studentId) {
        return evaluationRepository.findByStudentId(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Evaluation> getEvaluationsByExamId(Long examId) {
        return evaluationRepository.findByExamId(examId);
    }
}