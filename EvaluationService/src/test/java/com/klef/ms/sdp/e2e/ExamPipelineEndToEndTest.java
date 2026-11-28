package com.klef.ms.sdp.e2e;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;

import com.klef.ms.sdp.client.ExamClient;
import com.klef.ms.sdp.client.SubmissionClient;
import com.klef.ms.sdp.dto.AnswerKeyResponseDto;
import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.StudentAnswerDto;
import com.klef.ms.sdp.dto.SubmissionResponseDto;
import com.klef.ms.sdp.entity.Evaluation;
import com.klef.ms.sdp.entity.EvaluationStatus;
import com.klef.ms.sdp.repository.EvaluationRepository;
import com.klef.ms.sdp.service.EvaluationService;
import com.klef.ms.sdp.service.EvaluationServiceImpl;

/**
 * Reliable End-to-End Demonstration Test Suite.
 * Validates the complete pipeline:
 * 1. Submission verification via SubmissionClient
 * 2. Answer key retrieval and validation via ExamClient
 * 3. Exact automated scoring calculation
 * 4. Status progression and result persistence
 */
class ExamPipelineEndToEndTest {

    private EvaluationService evaluationService;
    private InMemoryEvaluationRepo inMemoryRepo;
    private MockSubmissionClient mockSubmissionClient;
    private MockExamClient mockExamClient;

    @BeforeEach
    void setUp() {
        inMemoryRepo = new InMemoryEvaluationRepo();
        mockSubmissionClient = new MockSubmissionClient();
        mockExamClient = new MockExamClient();
        evaluationService = new EvaluationServiceImpl(inMemoryRepo, mockSubmissionClient, mockExamClient);
    }

    @Test
    @DisplayName("End-to-End Exam Grading Pipeline: student takes 3-question exam and receives accurate automatic score")
    void testEndToEndExamAutoGradingPipeline() {
        // Step 1: Submission attempt initialized by student
        Long submissionId = 500L;
        Long studentId = 25L;
        Long examId = 80L;

        SubmissionResponseDto subDto = new SubmissionResponseDto(
                submissionId, studentId, examId, "SUBMITTED",
                LocalDateTime.now().minusMinutes(45), LocalDateTime.now()
        );
        mockSubmissionClient.stub(submissionId, subDto);

        // Step 2: Exam questions & official answer key established by instructor
        // Q1 (20 marks) -> A
        // Q2 (30 marks) -> B
        // Q3 (50 marks) -> D
        List<AnswerKeyResponseDto> answerKey = List.of(
                new AnswerKeyResponseDto(1L, "A", 20),
                new AnswerKeyResponseDto(2L, "B", 30),
                new AnswerKeyResponseDto(3L, "D", 50)
        );
        mockExamClient.stub(examId, answerKey);

        // Step 3: Student completes examination with submitted answers:
        // Q1 -> "A" (Correct  -> +20)
        // Q2 -> "C" (Wrong    -> +0)
        // Q3 -> "d" (Correct  -> +50, case-insensitive match)
        List<StudentAnswerDto> studentAnswers = List.of(
                new StudentAnswerDto(1L, "A"),
                new StudentAnswerDto(2L, "C"),
                new StudentAnswerDto(3L, "d")
        );

        AutoEvaluateRequest request = new AutoEvaluateRequest(
                submissionId, studentId, examId, studentAnswers
        );

        // Step 4: Execute automated evaluation pipeline
        Evaluation evaluated = evaluationService.autoEvaluateSubmission(request);

        // Step 5: Assert pipeline results with AssertJ
        assertThat(evaluated).isNotNull();
        assertThat(evaluated.getId()).isNotNull();
        assertThat(evaluated.getSubmissionId()).isEqualTo(submissionId);
        assertThat(evaluated.getStudentId()).isEqualTo(studentId);
        assertThat(evaluated.getExamId()).isEqualTo(examId);

        // Verify score calculation (20 + 50 = 70 out of 100)
        assertThat(evaluated.getTotalScore()).isEqualTo(70.0);
        assertThat(evaluated.getMaxScore()).isEqualTo(100.0);
        assertThat(evaluated.getStatus()).isEqualTo(EvaluationStatus.COMPLETED);
        assertThat(evaluated.getRemarks()).contains("2/3 correct");
        assertThat(evaluated.getEvaluatedAt()).isNotNull();

        // Verify result is queryable from persistence
        Evaluation persisted = evaluationService.getEvaluationById(evaluated.getId());
        assertThat(persisted).isNotNull();
        assertThat(persisted.getTotalScore()).isEqualTo(70.0);
    }

    // Lightweight in-memory test doubles for zero-flakiness pipeline execution
    private static class MockSubmissionClient implements SubmissionClient {
        private SubmissionResponseDto stubbed;
        void stub(Long id, SubmissionResponseDto dto) { this.stubbed = dto; }
        @Override
        public SubmissionResponseDto getSubmissionById(Long id) { return stubbed; }
    }

    private static class MockExamClient implements ExamClient {
        private List<AnswerKeyResponseDto> stubbed;
        void stub(Long examId, List<AnswerKeyResponseDto> list) { this.stubbed = list; }
        @Override
        public List<AnswerKeyResponseDto> getAnswerKey(Long examId, String serviceName) { return stubbed; }
    }

    private static class InMemoryEvaluationRepo implements EvaluationRepository {
        private final List<Evaluation> store = new ArrayList<>();
        private long counter = 1;

        @Override
        public <S extends Evaluation> S save(S entity) {
            if (entity.getId() == null) {
                entity.setId(counter++);
            }
            store.removeIf(e -> e.getId().equals(entity.getId()));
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

        @Override public boolean existsById(Long id) { return store.stream().anyMatch(e -> e.getId().equals(id)); }
        @Override public List<Evaluation> findAll() { return new ArrayList<>(store); }
        @Override public List<Evaluation> findAllById(Iterable<Long> ids) { return List.of(); }
        @Override public long count() { return store.size(); }
        @Override public void deleteById(Long id) { store.removeIf(e -> e.getId().equals(id)); }
        @Override public void delete(Evaluation entity) { store.remove(entity); }
        @Override public void deleteAllById(Iterable<? extends Long> ids) {}
        @Override public void deleteAll(Iterable<? extends Evaluation> entities) {}
        @Override public void deleteAll() { store.clear(); }
        @Override public List<Evaluation> findAll(Sort sort) { return List.of(); }
        @Override public Page<Evaluation> findAll(Pageable pageable) { return Page.empty(); }
        @Override public <S extends Evaluation> List<S> saveAll(Iterable<S> entities) { return List.of(); }
        @Override public void flush() {}
        @Override public <S extends Evaluation> S saveAndFlush(S entity) { return save(entity); }
        @Override public <S extends Evaluation> List<S> saveAllAndFlush(Iterable<S> entities) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<Evaluation> entities) {}
        @Override public void deleteAllByIdInBatch(Iterable<Long> ids) {}
        @Override public void deleteAllInBatch() {}
        @Override public Evaluation getOne(Long id) { return findById(id).orElse(null); }
        @Override public Evaluation getById(Long id) { return findById(id).orElse(null); }
        @Override public Evaluation getReferenceById(Long id) { return findById(id).orElse(null); }
        @Override public <S extends Evaluation> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends Evaluation> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends Evaluation> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends Evaluation> Page<S> findAll(Example<S> example, Pageable pageable) { return Page.empty(); }
        @Override public <S extends Evaluation> long count(Example<S> example) { return 0; }
        @Override public <S extends Evaluation> boolean exists(Example<S> example) { return false; }
        @Override public <S extends Evaluation, R> R findBy(Example<S> example, java.util.function.Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { return null; }
    }
}
