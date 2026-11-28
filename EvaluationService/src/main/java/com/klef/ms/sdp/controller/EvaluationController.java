package com.klef.ms.sdp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.dto.EvaluationResponse;
import com.klef.ms.sdp.entity.Evaluation;
import com.klef.ms.sdp.security.CurrentUser;
import com.klef.ms.sdp.service.EvaluationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/evaluations")
@RequiredArgsConstructor
@Tag(name = "Evaluation Controller", description = "Endpoints for managing exam evaluations and grades")
public class EvaluationController {

    private final EvaluationService evaluationService;

    @Operation(summary = "Submit an evaluation", description = "Evaluates an exam submission, updates its score, and returns the result.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Evaluation created or updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request body")
    })
    @PreAuthorize("hasRole('Admin')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<EvaluationResponse> evaluateSubmission(@Valid @RequestBody EvaluateSubmissionRequest request) {
        Evaluation evaluated = evaluationService.evaluateSubmission(request);
        return new ResponseEntity<>(EvaluationResponse.fromEntity(evaluated), HttpStatus.CREATED);
    }

    @Operation(summary = "Auto-evaluate submission", description = "Automatically grades student answers against the exam answer key.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Auto-evaluation completed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request body"),
        @ApiResponse(responseCode = "404", description = "Submission or exam answer key not found")
    })
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @PostMapping("/auto")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<EvaluationResponse> autoEvaluateSubmission(@Valid @RequestBody AutoEvaluateRequest request) {
        CurrentUser.requireOwner(request.studentId());
        Evaluation evaluated = evaluationService.autoEvaluateSubmission(request);
        return new ResponseEntity<>(EvaluationResponse.fromEntity(evaluated), HttpStatus.CREATED);
    }

    @Operation(summary = "Get evaluation by ID", description = "Retrieves an evaluation record by its primary key.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Evaluation retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Evaluation not found")
    })
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/{id}")
    public ResponseEntity<EvaluationResponse> getEvaluationById(@PathVariable("id") Long id) {
        Evaluation evaluation = evaluationService.getEvaluationById(id);
        CurrentUser.requireOwner(evaluation.getStudentId());
        return ResponseEntity.ok(EvaluationResponse.fromEntity(evaluation));
    }

    @Operation(summary = "Get evaluation by Submission ID", description = "Retrieves the evaluation for a specific exam submission.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Evaluation retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Evaluation not found for this submission")
    })
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/submission/{submissionId}")
    public ResponseEntity<EvaluationResponse> getEvaluationBySubmissionId(@PathVariable("submissionId") Long submissionId) {
        Evaluation evaluation = evaluationService.getEvaluationBySubmissionId(submissionId);
        CurrentUser.requireOwner(evaluation.getStudentId());
        return ResponseEntity.ok(EvaluationResponse.fromEntity(evaluation));
    }

    @Operation(summary = "Get evaluations by Student ID", description = "Retrieves all evaluation records belonging to a student.")
    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<EvaluationResponse>> getEvaluationsByStudentId(@PathVariable("studentId") Long studentId) {
        CurrentUser.requireOwner(studentId);
        List<Evaluation> evaluations = evaluationService.getEvaluationsByStudentId(studentId);
        List<EvaluationResponse> responseList = evaluations.stream()
                .map(EvaluationResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(responseList);
    }

    @Operation(summary = "Get evaluations by Exam ID", description = "Retrieves all evaluation records for a specific exam.")
    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/exam/{examId}")
    public ResponseEntity<List<EvaluationResponse>> getEvaluationsByExamId(@PathVariable("examId") Long examId) {
        List<Evaluation> evaluations = evaluationService.getEvaluationsByExamId(examId);
        List<EvaluationResponse> responseList = evaluations.stream()
                .map(EvaluationResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(responseList);
    }
}