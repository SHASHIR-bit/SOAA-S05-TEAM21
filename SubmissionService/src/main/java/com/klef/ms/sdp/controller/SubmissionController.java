package com.klef.ms.sdp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.ms.sdp.dto.EvaluationResponseDto;
import com.klef.ms.sdp.dto.StartSubmissionRequest;
import com.klef.ms.sdp.dto.SubmissionResponse;
import com.klef.ms.sdp.entity.Submission;
import com.klef.ms.sdp.security.CurrentUser;
import com.klef.ms.sdp.service.SubmissionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    // 1. Start Exam (creates a new submission with validation)
    @PreAuthorize("hasRole('Student')")
    @PostMapping("/start")
    public ResponseEntity<SubmissionResponse> startExam(@Valid @RequestBody StartSubmissionRequest request) {
        CurrentUser.requireOwner(request.studentId());
        Submission submission = new Submission();
        submission.setStudentId(request.studentId());
        submission.setExamId(request.examId());

        Submission created = submissionService.startSubmission(submission);
        return new ResponseEntity<>(SubmissionResponse.fromEntity(created), HttpStatus.CREATED);
    }

    // 2. Submit Exam (finalizes the submission attempt)
    @PreAuthorize("hasRole('Student')")
    @PutMapping("/{id}/submit")
    public ResponseEntity<SubmissionResponse> submitExam(@PathVariable("id") Long id) {
        requireOwnerOfSubmission(id);
        Submission updated = submissionService.submitExam(id);
        return ResponseEntity.ok(SubmissionResponse.fromEntity(updated));
    }

    // 3. Get Submission by ID
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/{id}")
    public ResponseEntity<SubmissionResponse> getSubmissionById(@PathVariable("id") Long id) {
        Submission submission = submissionService.getSubmissionById(id);
        CurrentUser.requireOwner(submission.getStudentId());
        return ResponseEntity.ok(SubmissionResponse.fromEntity(submission));
    }

    // 4. Get Submissions by Student ID
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<SubmissionResponse>> getSubmissionsByStudent(@PathVariable("studentId") Long studentId) {
        CurrentUser.requireOwner(studentId);
        List<Submission> submissions = submissionService.getSubmissionsByStudent(studentId);
        List<SubmissionResponse> responseList = submissions.stream()
                .map(SubmissionResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(responseList);
    }

    // 5. Get Submissions by Exam ID
    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/exam/{examId}")
    public ResponseEntity<List<SubmissionResponse>> getSubmissionsByExam(@PathVariable("examId") Long examId) {
        List<Submission> submissions = submissionService.getSubmissionsByExam(examId);
        List<SubmissionResponse> responseList = submissions.stream()
                .map(SubmissionResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(responseList);
    }

    // 6. Get Evaluation for Submission via Service-to-Service call
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/{id}/evaluation")
    public ResponseEntity<EvaluationResponseDto> getEvaluationForSubmission(@PathVariable("id") Long id) {
        requireOwnerOfSubmission(id);
        EvaluationResponseDto evaluation = submissionService.getEvaluationBySubmissionId(id);
        return ResponseEntity.ok(evaluation);
    }

    // only students are limited to their own attempts, so only look the attempt up for them
    private void requireOwnerOfSubmission(Long id) {
        if (CurrentUser.isStudent()) {
            CurrentUser.requireOwner(submissionService.getSubmissionById(id).getStudentId());
        }
    }
}
