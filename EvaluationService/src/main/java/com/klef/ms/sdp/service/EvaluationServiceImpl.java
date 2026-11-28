package com.klef.ms.sdp.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.ms.sdp.client.ExamClient;
import com.klef.ms.sdp.client.SubmissionClient;
import com.klef.ms.sdp.dto.AnswerKeyResponseDto;
import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.dto.StudentAnswerDto;
import com.klef.ms.sdp.dto.SubmissionResponseDto;
import com.klef.ms.sdp.entity.Evaluation;
import com.klef.ms.sdp.entity.EvaluationStatus;
import com.klef.ms.sdp.exception.ResourceNotFoundException;
import com.klef.ms.sdp.repository.EvaluationRepository;

@Service
public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final SubmissionClient submissionClient;
    private final ExamClient examClient;

    public EvaluationServiceImpl(EvaluationRepository evaluationRepository, SubmissionClient submissionClient) {
        this(evaluationRepository, submissionClient, null);
    }

    @Autowired
    public EvaluationServiceImpl(EvaluationRepository evaluationRepository, SubmissionClient submissionClient, ExamClient examClient) {
        this.evaluationRepository = evaluationRepository;
        this.submissionClient = submissionClient;
        this.examClient = examClient;
    }

    @Override
    @Transactional
    public Evaluation evaluateSubmission(EvaluateSubmissionRequest request) {
        // 1. Cross-service validation: Verify submission exists in SubmissionService via Feign
        SubmissionResponseDto submission;
        try {
            submission = submissionClient.getSubmissionById(request.submissionId());
        } catch (feign.FeignException.Forbidden e) {
            // SubmissionService refused: the caller doesn't own this attempt
            throw new org.springframework.security.access.AccessDeniedException("You can only grade your own submission");
        } catch (Exception e) {
            throw new ResourceNotFoundException("Failed to verify submission with SubmissionService: " + e.getMessage());
        }
        if (submission == null) {
            throw new ResourceNotFoundException("Submission ID " + request.submissionId() + " does not exist.");
        }
        // the attempt must belong to this student and this exam
        if (!java.util.Objects.equals(submission.studentId(), request.studentId())
                || !java.util.Objects.equals(submission.examId(), request.examId())) {
            throw new org.springframework.security.access.AccessDeniedException("This submission does not match the student and exam given");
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
    @Transactional
    public Evaluation autoEvaluateSubmission(AutoEvaluateRequest request) {
        // 1. Cross-service validation: Verify submission exists in SubmissionService via Feign
        SubmissionResponseDto submission;
        try {
            submission = submissionClient.getSubmissionById(request.submissionId());
        } catch (feign.FeignException.Forbidden e) {
            // SubmissionService refused: the caller doesn't own this attempt
            throw new org.springframework.security.access.AccessDeniedException("You can only grade your own submission");
        } catch (Exception e) {
            throw new ResourceNotFoundException("Failed to verify submission with SubmissionService: " + e.getMessage());
        }
        if (submission == null) {
            throw new ResourceNotFoundException("Submission ID " + request.submissionId() + " does not exist.");
        }
        // the attempt must belong to this student and this exam
        if (!java.util.Objects.equals(submission.studentId(), request.studentId())
                || !java.util.Objects.equals(submission.examId(), request.examId())) {
            throw new org.springframework.security.access.AccessDeniedException("This submission does not match the student and exam given");
        }

        // 2. Fetch Answer Key from ExamService via Feign
        if (examClient == null) {
            throw new ResourceNotFoundException("Exam client is unavailable for automated grading.");
        }

        List<AnswerKeyResponseDto> answerKeyList;
        try {
            answerKeyList = examClient.getAnswerKey(request.examId());
        } catch (Exception e) {
            throw new ResourceNotFoundException("Failed to retrieve answer key from ExamService: " + e.getMessage());
        }

        if (answerKeyList == null || answerKeyList.isEmpty()) {
            throw new ResourceNotFoundException("No answer key or questions found for exam ID: " + request.examId());
        }

        // 3. Map student answers: questionId -> selectedOption
        Map<Long, String> studentAnswersMap = new HashMap<>();
        if (request.answers() != null) {
            for (StudentAnswerDto ans : request.answers()) {
                if (ans.questionId() != null && ans.selectedOption() != null) {
                    studentAnswersMap.put(ans.questionId(), ans.selectedOption().trim().toUpperCase());
                }
            }
        }

        // 4. Score comparison
        double totalScore = 0.0;
        double maxScore = 0.0;
        int correctCount = 0;
        int totalQuestions = answerKeyList.size();

        for (AnswerKeyResponseDto q : answerKeyList) {
            double qMarks = q.marks() != null ? q.marks().doubleValue() : 1.0;
            maxScore += qMarks;

            String studentAns = studentAnswersMap.get(q.questionId());
            if (studentAns != null && q.correctOption() != null
                    && studentAns.equalsIgnoreCase(q.correctOption().trim())) {
                totalScore += qMarks;
                correctCount++;
            }
        }

        double percentage = maxScore > 0 ? (totalScore / maxScore) * 100.0 : 0.0;
        String remarks = String.format("Auto-graded: %d/%d correct. Score: %.1f/%.1f (%.1f%%)",
                correctCount, totalQuestions, totalScore, maxScore, percentage);

        // 5. Persist evaluation
        Evaluation evaluation = evaluationRepository.findBySubmissionId(request.submissionId())
                .orElse(new Evaluation());

        evaluation.setSubmissionId(request.submissionId());
        evaluation.setStudentId(request.studentId());
        evaluation.setExamId(request.examId());
        evaluation.setTotalScore(totalScore);
        evaluation.setMaxScore(maxScore);
        evaluation.setStatus(EvaluationStatus.COMPLETED);
        evaluation.setEvaluatedAt(LocalDateTime.now());
        evaluation.setRemarks(remarks);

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
