package com.klef.ms.sdp.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
class ExamServiceImplTest {

    @Mock
    private ExamRepository examRepository;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private ExamServiceImpl examService;

    private Exam createSampleExam(Long id) {
        return Exam.builder()
                .examId(id)
                .title("Software Architecture Exam")
                .description("Midterm test on Microservices")
                .duration(60)
                .totalMarks(100)
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(2))
                .status("ACTIVE")
                .createdBy(101L)
                .build();
    }

    private ExamRequest createSampleExamRequest() {
        ExamRequest request = new ExamRequest();
        request.setTitle("Software Architecture Exam");
        request.setDescription("Midterm test on Microservices");
        request.setDuration(60);
        request.setTotalMarks(100);
        request.setStartTime(LocalDateTime.now());
        request.setEndTime(LocalDateTime.now().plusHours(2));
        request.setStatus("ACTIVE");
        request.setCreatedBy(101L);
        return request;
    }

    @Test
    @DisplayName("saveExam should persist exam and return mapped ExamResponse")
    void saveExam_shouldPersistAndReturnExamResponse() {
        ExamRequest request = createSampleExamRequest();
        Exam savedExam = createSampleExam(1L);

        when(examRepository.save(any(Exam.class))).thenReturn(savedExam);

        ExamResponse response = examService.saveExam(request);

        assertThat(response).isNotNull();
        assertThat(response.getExamId()).isEqualTo(1L);
        assertThat(response.getTitle()).isEqualTo("Software Architecture Exam");
        assertThat(response.getDuration()).isEqualTo(60);
        assertThat(response.getTotalMarks()).isEqualTo(100);
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        verify(examRepository).save(any(Exam.class));
    }

    @Test
    @DisplayName("getExamById should return exam response when exam exists")
    void getExamById_whenExists_shouldReturnExamResponse() {
        Exam exam = createSampleExam(5L);
        when(examRepository.findById(5L)).thenReturn(Optional.of(exam));

        ExamResponse response = examService.getExamById(5L);

        assertThat(response).isNotNull();
        assertThat(response.getExamId()).isEqualTo(5L);
        assertThat(response.getTitle()).isEqualTo(exam.getTitle());
    }

    @Test
    @DisplayName("getExamById should throw ResourceNotFoundException when exam does not exist")
    void getExamById_whenNotFound_shouldThrowResourceNotFoundException() {
        when(examRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> examService.getExamById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("getAllExams should return list of mapped ExamResponses")
    void getAllExams_shouldReturnAllExamResponses() {
        Exam exam1 = createSampleExam(1L);
        Exam exam2 = createSampleExam(2L);
        when(examRepository.findAll()).thenReturn(List.of(exam1, exam2));

        List<ExamResponse> result = examService.getAllExams();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getExamId()).isEqualTo(1L);
        assertThat(result.get(1).getExamId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("deleteExam should cascade delete questions and remove exam")
    void deleteExam_whenExists_shouldCascadeDeleteQuestionsAndExam() {
        Exam exam = createSampleExam(10L);
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));

        examService.deleteExam(10L);

        verify(questionRepository).deleteByExamId(10L);
        verify(examRepository).delete(exam);
    }

    @Test
    @DisplayName("deleteExam should throw ResourceNotFoundException when exam missing")
    void deleteExam_whenNotFound_shouldThrowResourceNotFoundException() {
        when(examRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> examService.deleteExam(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("404");
    }

    @Test
    @DisplayName("saveQuestion should validate exam and persist question")
    void saveQuestion_whenExamExists_shouldSaveAndReturn() {
        Exam exam = createSampleExam(20L);
        when(examRepository.findById(20L)).thenReturn(Optional.of(exam));

        QuestionRequest qRequest = new QuestionRequest();
        qRequest.setQuestionText("What is Eureka?");
        qRequest.setOptionA("Service Discovery");
        qRequest.setOptionB("Database");
        qRequest.setOptionC("Message Broker");
        qRequest.setOptionD("Load Balancer");
        qRequest.setCorrectOption("A");
        qRequest.setMarks(10);

        Question savedQuestion = Question.builder()
                .questionId(1L)
                .questionText("What is Eureka?")
                .optionA("Service Discovery")
                .optionB("Database")
                .optionC("Message Broker")
                .optionD("Load Balancer")
                .correctOption("A")
                .marks(10)
                .examId(20L)
                .build();

        when(questionRepository.save(any(Question.class))).thenReturn(savedQuestion);

        QuestionResponse response = examService.saveQuestion(20L, qRequest);

        assertThat(response).isNotNull();
        assertThat(response.getQuestionId()).isEqualTo(1L);
        assertThat(response.getQuestionText()).isEqualTo("What is Eureka?");
        assertThat(response.getExamId()).isEqualTo(20L);
    }

    @Test
    @DisplayName("getAnswerKey should return answer keys with correct options and marks")
    void getAnswerKey_whenQuestionsExist_shouldReturnAnswerKeys() {
        Exam exam = createSampleExam(30L);
        when(examRepository.findById(30L)).thenReturn(Optional.of(exam));

        Question q1 = Question.builder().questionId(101L).examId(30L).correctOption("A").marks(20).build();
        Question q2 = Question.builder().questionId(102L).examId(30L).correctOption("C").marks(25).build();

        when(questionRepository.findByExamId(30L)).thenReturn(List.of(q1, q2));

        List<AnswerKeyResponse> answerKeys = examService.getAnswerKey(30L);

        assertThat(answerKeys).hasSize(2);
        assertThat(answerKeys.get(0).getQuestionId()).isEqualTo(101L);
        assertThat(answerKeys.get(0).getCorrectOption()).isEqualTo("A");
        assertThat(answerKeys.get(0).getMarks()).isEqualTo(20);
        assertThat(answerKeys.get(1).getQuestionId()).isEqualTo(102L);
        assertThat(answerKeys.get(1).getCorrectOption()).isEqualTo("C");
        assertThat(answerKeys.get(1).getMarks()).isEqualTo(25);
    }
}
