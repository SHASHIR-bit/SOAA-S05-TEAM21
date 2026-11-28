package com.klef.ms.sdp.ai.service;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klef.ms.sdp.ai.client.ExamServiceClient;
import com.klef.ms.sdp.ai.dto.AiGenerateExamRequest;
import com.klef.ms.sdp.ai.dto.AiGeneratedExamResponse;
import com.klef.ms.sdp.ai.dto.AiGeneratedQuestionDto;
import com.klef.ms.sdp.ai.dto.ExamRequest;
import com.klef.ms.sdp.ai.dto.ExamResponse;
import com.klef.ms.sdp.ai.dto.QuestionRequest;
import com.klef.ms.sdp.ai.dto.QuestionResponse;

@ExtendWith(MockitoExtension.class)
class AiExamGeneratorServiceTest {

    @Mock
    private GeminiApiService geminiApiService;

    @Mock
    private ExamServiceClient examServiceClient;

    @InjectMocks
    private AiExamGeneratorService generatorService;

    private AiGeneratedExamResponse sampleGeneratedExam() {
        List<AiGeneratedQuestionDto> questions = List.of(
                AiGeneratedQuestionDto.builder()
                        .questionText("What is Spring Boot?")
                        .optionA("Framework")
                        .optionB("IDE")
                        .optionC("Language")
                        .optionD("DB")
                        .correctOption("A")
                        .marks(10)
                        .build(),
                AiGeneratedQuestionDto.builder()
                        .questionText("What is Eureka?")
                        .optionA("Database")
                        .optionB("Service Registry")
                        .optionC("Testing Tool")
                        .optionD("Compiler")
                        .correctOption("B")
                        .marks(10)
                        .build()
        );

        return AiGeneratedExamResponse.builder()
                .title("Spring Boot Exam")
                .description("Assessment on Microservices")
                .duration(45)
                .totalMarks(20)
                .questions(questions)
                .status("GENERATED")
                .build();
    }

    @Test
    @DisplayName("generateExam with autoPublish=false should generate without calling ExamService")
    void generateExam_previewOnly_shouldNotPersist() {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("Spring Boot")
                .numberOfQuestions(2)
                .autoPublish(false)
                .build();

        when(geminiApiService.generateExamContent(request)).thenReturn(sampleGeneratedExam());

        AiGeneratedExamResponse result = generatorService.generateExam(request);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Spring Boot Exam");
        assertThat(result.getQuestions()).hasSize(2);
        assertThat(result.getExamId()).isNull();
        verify(examServiceClient, never()).saveExam(any());
    }

    @Test
    @DisplayName("generateExam with autoPublish=true should persist Exam and Questions to ExamService")
    void generateExam_autoPublish_shouldPersistToExamService() {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("Spring Boot")
                .numberOfQuestions(2)
                .autoPublish(true)
                .createdBy(24L)
                .build();

        when(geminiApiService.generateExamContent(request)).thenReturn(sampleGeneratedExam());

        ExamResponse savedExam = ExamResponse.builder()
                .examId(999L)
                .title("Spring Boot Exam")
                .build();
        when(examServiceClient.saveExam(any(ExamRequest.class))).thenReturn(savedExam);

        when(examServiceClient.saveQuestion(eq(999L), any(QuestionRequest.class)))
                .thenReturn(QuestionResponse.builder().questionId(1L).examId(999L).build());

        AiGeneratedExamResponse result = generatorService.generateExam(request);

        assertThat(result).isNotNull();
        assertThat(result.getExamId()).isEqualTo(999L);
        assertThat(result.getStatus()).isEqualTo("SAVED_TO_EXAM_SERVICE");
        assertThat(result.getMessage()).contains("999");
        verify(examServiceClient).saveExam(any(ExamRequest.class));
        verify(examServiceClient, org.mockito.Mockito.times(2)).saveQuestion(eq(999L), any(QuestionRequest.class));
    }
}
