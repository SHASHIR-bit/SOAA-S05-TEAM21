package com.klef.ms.sdp.ai.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.klef.ms.sdp.ai.client.ExamServiceClient;
import com.klef.ms.sdp.ai.dto.AiGenerateExamRequest;
import com.klef.ms.sdp.ai.dto.AiGeneratedExamResponse;
import com.klef.ms.sdp.ai.dto.AiGeneratedQuestionDto;
import com.klef.ms.sdp.ai.dto.ExamRequest;
import com.klef.ms.sdp.ai.dto.ExamResponse;
import com.klef.ms.sdp.ai.dto.QuestionRequest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiExamGeneratorService {

    private final GeminiApiService geminiApiService;
    private final ExamServiceClient examServiceClient;

    public AiGeneratedExamResponse generateExam(AiGenerateExamRequest request) {
        log.info("Generating exam via AI on topic='{}', questionCount={}, difficulty='{}'",
                request.getTopic(), request.getNumberOfQuestions(), request.getDifficulty());

        // 1. Generate questions and structure using Gemini
        AiGeneratedExamResponse response = geminiApiService.generateExamContent(request);

        // 2. If autoPublish is requested, persist directly to ExamService
        if (Boolean.TRUE.equals(request.getAutoPublish())) {
            return publishToExamService(response, request.getCreatedBy());
        }

        return response;
    }

    public AiGeneratedExamResponse publishToExamService(AiGeneratedExamResponse generatedExam, Long createdBy) {
        log.info("Publishing AI-generated exam '{}' to ExamService", generatedExam.getTitle());

        try {
            Long creatorId = (createdBy != null && createdBy > 0) ? createdBy : 1L;

            ExamRequest examRequest = ExamRequest.builder()
                    .title(generatedExam.getTitle())
                    .description(generatedExam.getDescription())
                    .duration(generatedExam.getDuration())
                    .totalMarks(generatedExam.getTotalMarks())
                    .startTime(LocalDateTime.now())
                    .endTime(LocalDateTime.now().plusMonths(3))
                    .status("ACTIVE")
                    .createdBy(creatorId)
                    .build();

            // Create Exam
            ExamResponse savedExam = examServiceClient.saveExam(examRequest);
            Long examId = savedExam.getExamId();
            generatedExam.setExamId(examId);

            log.info("Exam created in ExamService with ID={}. Now creating {} questions...",
                    examId, generatedExam.getQuestions().size());

            // Create Questions
            for (AiGeneratedQuestionDto q : generatedExam.getQuestions()) {
                QuestionRequest qReq = QuestionRequest.builder()
                        .questionText(q.getQuestionText())
                        .optionA(q.getOptionA())
                        .optionB(q.getOptionB())
                        .optionC(q.getOptionC())
                        .optionD(q.getOptionD())
                        .correctOption(q.getCorrectOption())
                        .marks(q.getMarks())
                        .build();

                examServiceClient.saveQuestion(examId, qReq);
            }

            generatedExam.setStatus("SAVED_TO_EXAM_SERVICE");
            generatedExam.setMessage(String.format(
                    "Exam '%s' successfully generated and saved to ExamService with ID=%d (%d questions published).",
                    generatedExam.getTitle(), examId, generatedExam.getQuestions().size()
            ));

            return generatedExam;

        } catch (Exception e) {
            log.error("Failed to persist AI exam to ExamService", e);
            generatedExam.setStatus("FAILED_TO_PERSIST");
            generatedExam.setMessage("Exam generated via Gemini, but failed to save to ExamService: " + e.getMessage());
            return generatedExam;
        }
    }
}
