package com.klef.ms.sdp.submission.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.klef.ms.sdp.submission.entity.Submission;
import com.klef.ms.sdp.submission.entity.SubmissionStatus;
import com.klef.ms.sdp.submission.repository.SubmissionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SubmissionServiceImpl implements SubmissionService {

    private final SubmissionRepository submissionRepository;

    @Override
    public Submission startSubmission(Submission submission) {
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
                .orElseThrow(() -> new RuntimeException("Submission not found with ID: " + id));
    }

    @Override
    public List<Submission> getSubmissionsByStudent(Long studentId) {
        return submissionRepository.findByStudentId(studentId);
    }

    @Override
    public List<Submission> getSubmissionsByExam(Long examId) {
        return submissionRepository.findByExamId(examId);
    }
}