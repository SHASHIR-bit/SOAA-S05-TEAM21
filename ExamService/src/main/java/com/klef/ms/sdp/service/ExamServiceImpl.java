package com.klef.ms.sdp.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.ms.sdp.dto.AnswerKeyResponse;
import com.klef.ms.sdp.dto.ExamRequest;
import com.klef.ms.sdp.dto.ExamResponse;
import com.klef.ms.sdp.dto.QuestionRequest;
import com.klef.ms.sdp.dto.QuestionResponse;
import com.klef.ms.sdp.entity.Exam;
import com.klef.ms.sdp.entity.Question;
import com.klef.ms.sdp.exception.ResourceNotFoundException;
import com.klef.ms.sdp.repository.ExamRepository;
import com.klef.ms.sdp.repository.QuestionRepository;

@Service
public class ExamServiceImpl implements ExamService
{
    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private QuestionRepository questionRepository;


    // =========================
    // EXAM OPERATIONS
    // =========================

    @Override
    public ExamResponse saveExam(ExamRequest request)
    {
        Exam exam = Exam.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .duration(request.getDuration())
                .totalMarks(request.getTotalMarks())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .status(request.getStatus())
                .createdBy(request.getCreatedBy())
                .build();

        Exam savedExam = examRepository.save(exam);

        return mapToExamResponse(savedExam);
    }


    @Override
    public List<ExamResponse> getAllExams()
    {
        return examRepository.findAll()
                .stream()
                .map(this::mapToExamResponse)
                .collect(Collectors.toList());
    }


    @Override
    public ExamResponse getExamById(Long examId)
    {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        return mapToExamResponse(exam);
    }


    @Override
    public ExamResponse updateExam(Long examId, ExamRequest request)
    {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        exam.setTitle(request.getTitle());
        exam.setDescription(request.getDescription());
        exam.setDuration(request.getDuration());
        exam.setTotalMarks(request.getTotalMarks());
        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        exam.setStatus(request.getStatus());

        Exam updatedExam = examRepository.save(exam);

        return mapToExamResponse(updatedExam);
    }


    @Override
    @Transactional
    public void deleteExam(Long examId)
    {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        questionRepository.deleteByExamId(examId);
        examRepository.delete(exam);
    }


    @Override
    public ExamResponse scheduleExam(Long examId, ExamRequest request)
    {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        exam.setStatus(request.getStatus());

        Exam scheduledExam = examRepository.save(exam);

        return mapToExamResponse(scheduledExam);
    }


    // =========================
    // QUESTION OPERATIONS
    // =========================

    @Override
    public QuestionResponse saveQuestion(
            Long examId,
            QuestionRequest request)
    {
        examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        Question question = Question.builder()
                .examId(examId)
                .questionText(request.getQuestionText())
                .optionA(request.getOptionA())
                .optionB(request.getOptionB())
                .optionC(request.getOptionC())
                .optionD(request.getOptionD())
                .correctOption(request.getCorrectOption())
                .marks(request.getMarks())
                .build();

        Question savedQuestion = questionRepository.save(question);

        return mapToQuestionResponse(savedQuestion);
    }


    @Override
    public List<QuestionResponse> getQuestionsByExamId(Long examId)
    {
        examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        return questionRepository.findByExamId(examId)
                .stream()
                .map(this::mapToQuestionResponse)
                .collect(Collectors.toList());
    }


    @Override
    public QuestionResponse getQuestionById(Long questionId)
    {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Question not found with id : " + questionId));

        return mapToQuestionResponse(question);
    }


    @Override
    public QuestionResponse updateQuestion(
            Long questionId,
            QuestionRequest request)
    {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Question not found with id : " + questionId));

        question.setQuestionText(request.getQuestionText());
        question.setOptionA(request.getOptionA());
        question.setOptionB(request.getOptionB());
        question.setOptionC(request.getOptionC());
        question.setOptionD(request.getOptionD());
        question.setCorrectOption(request.getCorrectOption());
        question.setMarks(request.getMarks());

        Question updatedQuestion = questionRepository.save(question);

        return mapToQuestionResponse(updatedQuestion);
    }


    @Override
    public void deleteQuestion(Long questionId)
    {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Question not found with id : " + questionId));

        questionRepository.delete(question);
    }


    // =========================
    // ANSWER KEY
    // =========================

    @Override
    public List<AnswerKeyResponse> getAnswerKey(Long examId)
    {
        examRepository.findById(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam not found with id : " + examId));

        return questionRepository.findByExamId(examId)
                .stream()
                .map(this::mapToAnswerKeyResponse)
                .collect(Collectors.toList());
    }


    // =========================
    // MAPPING METHODS
    // =========================

    private ExamResponse mapToExamResponse(Exam exam)
    {
        return ExamResponse.builder()
                .examId(exam.getExamId())
                .title(exam.getTitle())
                .description(exam.getDescription())
                .duration(exam.getDuration())
                .totalMarks(exam.getTotalMarks())
                .startTime(exam.getStartTime())
                .endTime(exam.getEndTime())
                .status(exam.getStatus())
                .createdBy(exam.getCreatedBy())
                .build();
    }


    private QuestionResponse mapToQuestionResponse(Question question)
    {
        return QuestionResponse.builder()
                .questionId(question.getQuestionId())
                .examId(question.getExamId())
                .questionText(question.getQuestionText())
                .optionA(question.getOptionA())
                .optionB(question.getOptionB())
                .optionC(question.getOptionC())
                .optionD(question.getOptionD())
                .marks(question.getMarks())
                .build();
    }


    private AnswerKeyResponse mapToAnswerKeyResponse(Question question)
    {
        return AnswerKeyResponse.builder()
                .questionId(question.getQuestionId())
                .correctOption(question.getCorrectOption())
                .marks(question.getMarks())
                .build();
    }
}