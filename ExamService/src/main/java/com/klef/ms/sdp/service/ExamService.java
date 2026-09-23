package com.klef.ms.sdp.service;

import java.util.List;

import com.klef.ms.sdp.dto.AnswerKeyResponse;
import com.klef.ms.sdp.dto.ExamRequest;
import com.klef.ms.sdp.dto.ExamResponse;
import com.klef.ms.sdp.dto.QuestionRequest;
import com.klef.ms.sdp.dto.QuestionResponse;

public interface ExamService
{
    // Exam Operations
    ExamResponse saveExam(ExamRequest request);

    List<ExamResponse> getAllExams();

    ExamResponse getExamById(Long examId);

    ExamResponse updateExam(Long examId, ExamRequest request);

    void deleteExam(Long examId);

    ExamResponse scheduleExam(Long examId, ExamRequest request);


    // Question Operations
    QuestionResponse saveQuestion(Long examId, QuestionRequest request);

    List<QuestionResponse> getQuestionsByExamId(Long examId);

    QuestionResponse getQuestionById(Long questionId);

    QuestionResponse updateQuestion(Long questionId, QuestionRequest request);

    void deleteQuestion(Long questionId);


    // Used only by Evaluation Service
    List<AnswerKeyResponse> getAnswerKey(Long examId);
}