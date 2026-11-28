package com.klef.ms.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.ms.sdp.security.CurrentUser;

import com.klef.ms.sdp.dto.AnswerKeyResponse;
import com.klef.ms.sdp.dto.ExamRequest;
import com.klef.ms.sdp.dto.ExamResponse;
import com.klef.ms.sdp.dto.QuestionRequest;
import com.klef.ms.sdp.dto.QuestionResponse;
import com.klef.ms.sdp.service.ExamService;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/exam")
public class ExamController
{
    @Autowired
    private ExamService service;


    @Value("${server.port}")
    private String port;


    @GetMapping("/")
    public String home()
    {
        return "Exam Service Project";
    }


    @GetMapping("/instance")
    public String instance()
    {
        return "Exam Service instance running on port: " + port;
    }


    // =========================
    // EXAM OPERATIONS
    // =========================

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/add")
    public ResponseEntity<ExamResponse> saveExam(
            @Valid @RequestBody ExamRequest request)
    {
        return new ResponseEntity<>(
                service.saveExam(request),
                HttpStatus.CREATED);
    }


    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/displayall")
    public ResponseEntity<List<ExamResponse>> getAllExams()
    {
        System.out.println(
                "Exam Service instance running on port: " + port);

        return ResponseEntity.ok(service.getAllExams());
    }


    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/display/{examId}")
    public ResponseEntity<ExamResponse> getExamById(
            @PathVariable Long examId)
    {
        return ResponseEntity.ok(
                service.getExamById(examId));
    }


    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/update/{examId}")
    public ResponseEntity<ExamResponse> updateExam(
            @PathVariable Long examId,
            @Valid @RequestBody ExamRequest request)
    {
        return ResponseEntity.ok(
                service.updateExam(examId, request));
    }


    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/delete/{examId}")
    public ResponseEntity<String> deleteExam(
            @PathVariable Long examId)
    {
        service.deleteExam(examId);

        return ResponseEntity.ok(
                "Exam deleted successfully.");
    }


    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/schedule/{examId}")
    public ResponseEntity<ExamResponse> scheduleExam(
            @PathVariable Long examId,
            @Valid @RequestBody ExamRequest request)
    {
        return ResponseEntity.ok(
                service.scheduleExam(examId, request));
    }


    // =========================
    // QUESTION OPERATIONS
    // =========================

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/{examId}/questions/add")
    public ResponseEntity<QuestionResponse> saveQuestion(
            @PathVariable Long examId,
            @Valid @RequestBody QuestionRequest request)
    {
        return new ResponseEntity<>(
                service.saveQuestion(examId, request),
                HttpStatus.CREATED);
    }


    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/{examId}/questions")
    public ResponseEntity<List<QuestionResponse>> getQuestionsByExamId(
            @PathVariable Long examId)
    {
        return ResponseEntity.ok(
                service.getQuestionsByExamId(examId));
    }


    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/questions/{questionId}")
    public ResponseEntity<QuestionResponse> getQuestionById(
            @PathVariable Long questionId)
    {
        return ResponseEntity.ok(
                service.getQuestionById(questionId));
    }


    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/questions/update/{questionId}")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable Long questionId,
            @Valid @RequestBody QuestionRequest request)
    {
        return ResponseEntity.ok(
                service.updateQuestion(questionId, request));
    }


    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/questions/delete/{questionId}")
    public ResponseEntity<String> deleteQuestion(
            @PathVariable Long questionId)
    {
        service.deleteQuestion(questionId);

        return ResponseEntity.ok(
                "Question deleted successfully.");
    }


    // =========================
    // STUDENT EXAM PAPER
    // =========================

    @PreAuthorize("hasAnyRole('Admin', 'Student')")
    @GetMapping("/{examId}/paper")
    public ResponseEntity<List<QuestionResponse>> getExamPaper(
            @PathVariable Long examId)
    {
        if (CurrentUser.isStudent() && !"ACTIVE".equalsIgnoreCase(service.getExamById(examId).getStatus()))
        {
            throw new org.springframework.security.access.AccessDeniedException("This exam is not open yet");
        }
        return ResponseEntity.ok(
                service.getQuestionsByExamId(examId));
    }


    // =========================
    // INTERNAL ANSWER KEY
    // =========================

    // Instructors, and EvaluationService with its own service token (role Service) while grading
    @PreAuthorize("hasAnyRole('Admin', 'Student', 'Service')")
    @GetMapping("/{examId}/answer-key")
    public ResponseEntity<List<AnswerKeyResponse>> getAnswerKey(
            @PathVariable Long examId)
    {
        if (CurrentUser.isStudent())
        {
            // handled by GlobalExceptionHandler -> 403 with a JSON message
            throw new org.springframework.security.access.AccessDeniedException("Only instructors can view the answer key");
        }

        return ResponseEntity.ok(
                service.getAnswerKey(examId));
    }
}