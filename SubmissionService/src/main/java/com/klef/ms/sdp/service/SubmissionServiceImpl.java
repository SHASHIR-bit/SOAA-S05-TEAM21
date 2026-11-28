package com.klef.ms.sdp.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.klef.ms.sdp.client.EvaluationClient;
import com.klef.ms.sdp.dto.EvaluationResponseDto;
import com.klef.ms.sdp.entity.Submission;
import com.klef.ms.sdp.entity.SubmissionStatus;
import com.klef.ms.sdp.exception.ResourceNotFoundException;
import com.klef.ms.sdp.repository.SubmissionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SubmissionServiceImpl implements SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final EvaluationClient evaluationClient;

    @Override
    public Submission startSubmission(Submission submission) {
        Optional<Submission> existing = submissionRepository.findTopByStudentIdAndExamIdOrderByIdDesc(
                submission.getStudentId(), submission.getExamId());
        if (existing.isPresent() && existing.get().getStatus() == SubmissionStatus.IN_PROGRESS) {
            return existing.get();
        }

        submission.setStartedAt(LocalDateTime.now());
        submission.setStatus(SubmissionStatus.IN_PROGRESS);
        return submissionRepository.save(submission);
    }

    @Override
    public Submission submitExam(Long submissionId) {
        Submission submission = getSubmissionById(submissionId);
        submission.setSubmittedAt(LocalDateTime.now());
        submission.setStatus(SubmissionStatus.SUBMITTED);
        return submissionRepository.save(submission);
    }

    @Override
    public Submission getSubmissionById(Long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found with ID: " + id));
    }

    @Override
    public List<Submission> getSubmissionsByStudent(Long studentId) {
        return submissionRepository.findByStudentId(studentId);
    }

    @Override
    public List<Submission> getSubmissionsByExam(Long examId) {
        return submissionRepository.findByExamId(examId);
    }

    @Override
    public EvaluationResponseDto getEvaluationBySubmissionId(Long submissionId) {
        // Verify submission exists first
        getSubmissionById(submissionId);
        if (evaluationClient == null) {
            throw new ResourceNotFoundException("Evaluation service client is unavailable.");
        }
        EvaluationResponseDto evaluation = evaluationClient.getEvaluationBySubmissionId(submissionId);
        if (evaluation == null) {
            throw new ResourceNotFoundException("No evaluation found for submission ID: " + submissionId);
        }
        return evaluation;
    }
}
