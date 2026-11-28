package com.klef.ms.sdp.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;

import com.klef.ms.sdp.client.ExamClient;
import com.klef.ms.sdp.client.SubmissionClient;
import com.klef.ms.sdp.dto.AnswerKeyResponseDto;
import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.dto.EvaluationResponse;
import com.klef.ms.sdp.dto.StudentAnswerDto;
import com.klef.ms.sdp.dto.SubmissionResponseDto;
import com.klef.ms.sdp.entity.Evaluation;
import com.klef.ms.sdp.entity.EvaluationStatus;
import com.klef.ms.sdp.exception.ResourceNotFoundException;
import com.klef.ms.sdp.repository.EvaluationRepository;

class EvaluationServiceTest {

    private EvaluationService evaluationService;
    private MockEvaluationRepository evaluationRepository;
    private MockSubmissionClient submissionClient;
    private MockExamClient examClient;

    @BeforeEach
    void setUp() {
        evaluationRepository = new MockEvaluationRepository();
        submissionClient = new MockSubmissionClient();
        examClient = new MockExamClient();
        evaluationService = new EvaluationServiceImpl(evaluationRepository, submissionClient, examClient);
    }

    @Test
    @DisplayName("evaluateSubmission should validate submission via Feign client and persist completed evaluation")
    void testEvaluateSubmissionSuccess() {
        SubmissionResponseDto subDto = new SubmissionResponseDto(
                10L, 101L, 202L, "SUBMITTED", LocalDateTime.now(), LocalDateTime.now()
        );
        submissionClient.stubSubmission(10L, subDto);

        EvaluateSubmissionRequest request = new EvaluateSubmissionRequest(
                10L, 101L, 202L, 88.5, 100.0, "Outstanding performance"
        );

        Evaluation evaluated = evaluationService.evaluateSubmission(request);

        assertNotNull(evaluated);
        assertNotNull(evaluated.getId());
        assertEquals(10L, evaluated.getSubmissionId());
        assertEquals(101L, evaluated.getStudentId());
        assertEquals(202L, evaluated.getExamId());
        assertEquals(88.5, evaluated.getTotalScore());
        assertEquals(100.0, evaluated.getMaxScore());
        assertEquals(EvaluationStatus.COMPLETED, evaluated.getStatus());
        assertEquals("Outstanding performance", evaluated.getRemarks());
        assertNotNull(evaluated.getEvaluatedAt());
    }

    @Test
    @DisplayName("autoEvaluateSubmission should calculate total score correctly by comparing answers against answer key")
    void testAutoEvaluateSubmissionSuccess() {
        SubmissionResponseDto subDto = new SubmissionResponseDto(
                15L, 101L, 202L, "SUBMITTED", LocalDateTime.now(), LocalDateTime.now()
        );
        submissionClient.stubSubmission(15L, subDto);

        List<AnswerKeyResponseDto> keyList = List.of(
                new AnswerKeyResponseDto(1L, "A", 20),
                new AnswerKeyResponseDto(2L, "B", 20),
                new AnswerKeyResponseDto(3L, "C", 20)
        );
        examClient.stubAnswerKey(202L, keyList);

        List<StudentAnswerDto> studentAnswers = List.of(
                new StudentAnswerDto(1L, "A"),
                new StudentAnswerDto(2L, "D"),
                new StudentAnswerDto(3L, "C")
        );

        AutoEvaluateRequest request = new AutoEvaluateRequest(15L, 101L, 202L, studentAnswers);
        Evaluation result = evaluationService.autoEvaluateSubmission(request);

        assertNotNull(result);
        assertEquals(40.0, result.getTotalScore());
        assertEquals(60.0, result.getMaxScore());
        assertEquals(EvaluationStatus.COMPLETED, result.getStatus());
        assertTrue(result.getRemarks().contains("2/3 correct"));
    }

    @Test
    @DisplayName("evaluateSubmission should throw ResourceNotFoundException when submission does not exist in SubmissionService")
    void testEvaluateSubmissionNotFoundInSubmissionService() {
        EvaluateSubmissionRequest request = new EvaluateSubmissionRequest(
                999L, 101L, 202L, 75.0, 100.0, "Should fail"
        );

        assertThrows(ResourceNotFoundException.class, () -> {
            evaluationService.evaluateSubmission(request);
        });
    }

    @Test
    @DisplayName("getEvaluationById should return evaluation when found")
    void testGetEvaluationByIdSuccess() {
        Evaluation eval = new Evaluation();
        eval.setSubmissionId(5L);
        eval.setStudentId(50L);
        eval.setExamId(60L);
        eval.setTotalScore(90.0);
        eval.setMaxScore(100.0);
        eval.setStatus(EvaluationStatus.COMPLETED);
        Evaluation saved = evaluationRepository.save(eval);

        Evaluation found = evaluationService.getEvaluationById(saved.getId());

        assertNotNull(found);
        assertEquals(saved.getId(), found.getId());
        assertEquals(50L, found.getStudentId());
        assertEquals(90.0, found.getTotalScore());
    }

    @Test
    @DisplayName("getEvaluationById should throw ResourceNotFoundException for unknown ID")
    void testGetEvaluationByIdNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            evaluationService.getEvaluationById(9999L);
        });
    }

    @Test
    @DisplayName("getEvaluationBySubmissionId should return evaluation when found")
    void testGetEvaluationBySubmissionIdSuccess() {
        Evaluation eval = new Evaluation();
        eval.setSubmissionId(77L);
        eval.setStudentId(12L);
        eval.setExamId(34L);
        eval.setTotalScore(80.0);
        eval.setMaxScore(100.0);
        eval.setStatus(EvaluationStatus.COMPLETED);
        evaluationRepository.save(eval);

        Evaluation found = evaluationService.getEvaluationBySubmissionId(77L);

        assertNotNull(found);
        assertEquals(77L, found.getSubmissionId());
        assertEquals(80.0, found.getTotalScore());
    }

    @Test
    @DisplayName("getEvaluationsByStudentId should return matching evaluations")
    void testGetEvaluationsByStudentId() {
        Evaluation eval1 = new Evaluation();
        eval1.setSubmissionId(1L);
        eval1.setStudentId(200L);
        eval1.setExamId(10L);
        evaluationRepository.save(eval1);

        Evaluation eval2 = new Evaluation();
        eval2.setSubmissionId(2L);
        eval2.setStudentId(200L);
        eval2.setExamId(20L);
        evaluationRepository.save(eval2);

        List<Evaluation> results = evaluationService.getEvaluationsByStudentId(200L);
        assertNotNull(results);
        assertEquals(2, results.size());
    }

    @Test
    @DisplayName("getEvaluationsByExamId should return matching evaluations")
    void testGetEvaluationsByExamId() {
        Evaluation eval = new Evaluation();
        eval.setSubmissionId(3L);
        eval.setStudentId(301L);
        eval.setExamId(500L);
        evaluationRepository.save(eval);

        List<Evaluation> results = evaluationService.getEvaluationsByExamId(500L);
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals(301L, results.get(0).getStudentId());
    }

    @Test
    @DisplayName("EvaluationResponse DTO mapping from entity should map all fields accurately")
    void testEvaluationResponseDtoMapping() {
        Evaluation eval = new Evaluation();
        eval.setId(100L);
        eval.setSubmissionId(10L);
        eval.setStudentId(20L);
        eval.setExamId(30L);
        eval.setTotalScore(92.5);
        eval.setMaxScore(100.0);
        eval.setStatus(EvaluationStatus.COMPLETED);
        eval.setRemarks("Excellent");
        LocalDateTime now = LocalDateTime.now();
        eval.setEvaluatedAt(now);

        EvaluationResponse dto = EvaluationResponse.fromEntity(eval);

        assertEquals(100L, dto.id());
        assertEquals(10L, dto.submissionId());
        assertEquals(20L, dto.studentId());
        assertEquals(30L, dto.examId());
        assertEquals(92.5, dto.totalScore());
        assertEquals(100.0, dto.maxScore());
        assertEquals(EvaluationStatus.COMPLETED, dto.status());
        assertEquals("Excellent", dto.remarks());
        assertEquals(now, dto.evaluatedAt());
    }

    // Test doubles / simple mocks
    private static class MockEvaluationRepository implements EvaluationRepository {
        private final List<Evaluation> store = new ArrayList<>();
        private long idSeq = 1L;

        @Override
        public <S extends Evaluation> S save(S entity) {
            if (entity.getId() == null) {
                entity.setId(idSeq++);
            } else {
                store.removeIf(e -> e.getId().equals(entity.getId()));
            }
            store.add(entity);
            return entity;
        }

        @Override
        public Optional<Evaluation> findById(Long id) {
            return store.stream().filter(e -> e.getId().equals(id)).findFirst();
        }

        @Override
        public Optional<Evaluation> findBySubmissionId(Long submissionId) {
            return store.stream().filter(e -> e.getSubmissionId().equals(submissionId)).findFirst();
        }

        @Override
        public List<Evaluation> findByStudentId(Long studentId) {
            return store.stream().filter(e -> e.getStudentId().equals(studentId)).toList();
        }

        @Override
        public List<Evaluation> findByExamId(Long examId) {
            return store.stream().filter(e -> e.getExamId().equals(examId)).toList();
        }

        @Override public List<Evaluation> findAll() { return new ArrayList<>(store); }
        @Override public List<Evaluation> findAllById(Iterable<Long> ids) { return List.of(); }
        @Override public long count() { return store.size(); }
        @Override public void deleteById(Long id) { store.removeIf(e -> e.getId().equals(id)); }
        @Override public void delete(Evaluation entity) { store.remove(entity); }
        @Override public void deleteAllById(Iterable<? extends Long> ids) { }
        @Override public void deleteAll(Iterable<? extends Evaluation> entities) { }
        @Override public void deleteAll() { store.clear(); }
        @Override public boolean existsById(Long id) { return findById(id).isPresent(); }
        @Override public <S extends Evaluation> List<S> saveAll(Iterable<S> entities) { return List.of(); }
        @Override public void flush() { }
        @Override public <S extends Evaluation> S saveAndFlush(S entity) { return save(entity); }
        @Override public <S extends Evaluation> List<S> saveAllAndFlush(Iterable<S> entities) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<Evaluation> entities) { }
        @Override public void deleteAllByIdInBatch(Iterable<Long> ids) { }
        @Override public void deleteAllInBatch() { }
        @Override public Evaluation getOne(Long id) { return findById(id).orElse(null); }
        @Override public Evaluation getById(Long id) { return findById(id).orElse(null); }
        @Override public Evaluation getReferenceById(Long id) { return findById(id).orElse(null); }
        @Override public <S extends Evaluation> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends Evaluation> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends Evaluation> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends Evaluation> Page<S> findAll(Example<S> example, Pageable pageable) { return null; }
        @Override public <S extends Evaluation> long count(Example<S> example) { return 0; }
        @Override public <S extends Evaluation> boolean exists(Example<S> example) { return false; }
        @Override public <S extends Evaluation, R> R findBy(Example<S> example, java.util.function.Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { return null; }
        @Override public List<Evaluation> findAll(Sort sort) { return List.of(); }
        @Override public Page<Evaluation> findAll(Pageable pageable) { return null; }
    }

    private static class MockSubmissionClient implements SubmissionClient {
        private final java.util.Map<Long, SubmissionResponseDto> store = new java.util.HashMap<>();

        public void stubSubmission(Long id, SubmissionResponseDto dto) {
            store.put(id, dto);
        }

        @Override
        public SubmissionResponseDto getSubmissionById(Long id) {
            SubmissionResponseDto dto = store.get(id);
            if (dto == null) {
                throw new RuntimeException("Submission not found with ID: " + id);
            }
            return dto;
        }
    }

    private static class MockExamClient implements ExamClient {
        private final java.util.Map<Long, List<AnswerKeyResponseDto>> answerKeys = new java.util.HashMap<>();

        public void stubAnswerKey(Long examId, List<AnswerKeyResponseDto> list) {
            answerKeys.put(examId, list);
        }

        @Override
        public List<AnswerKeyResponseDto> getAnswerKey(Long examId, String serviceName) {
            List<AnswerKeyResponseDto> list = answerKeys.get(examId);
            if (list == null) {
                throw new RuntimeException("Answer key not found for exam ID: " + examId);
            }
            return list;
        }
    }
}
