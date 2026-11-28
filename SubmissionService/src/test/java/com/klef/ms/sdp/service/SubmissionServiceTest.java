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

import com.klef.ms.sdp.client.EvaluationClient;
import com.klef.ms.sdp.dto.EvaluationResponseDto;
import com.klef.ms.sdp.dto.SubmissionResponse;
import com.klef.ms.sdp.entity.Submission;
import com.klef.ms.sdp.entity.SubmissionStatus;
import com.klef.ms.sdp.exception.ResourceNotFoundException;
import com.klef.ms.sdp.repository.SubmissionRepository;

class SubmissionServiceTest {

    private SubmissionService submissionService;
    private MockSubmissionRepository repository;
    private MockEvaluationClient evaluationClient;

    @BeforeEach
    void setUp() {
        repository = new MockSubmissionRepository();
        evaluationClient = new MockEvaluationClient();
        submissionService = new SubmissionServiceImpl(repository, evaluationClient);
    }

    @Test
    @DisplayName("startSubmission should set startedAt, IN_PROGRESS status, and persist submission")
    void testStartSubmission() {
        Submission submission = new Submission();
        submission.setStudentId(101L);
        submission.setExamId(202L);

        Submission created = submissionService.startSubmission(submission);

        assertNotNull(created);
        assertNotNull(created.getId());
        assertEquals(101L, created.getStudentId());
        assertEquals(202L, created.getExamId());
        assertEquals(SubmissionStatus.IN_PROGRESS, created.getStatus());
        assertNotNull(created.getStartedAt());
    }

    @Test
    @DisplayName("submitExam should update status to SUBMITTED and record submittedAt timestamp")
    void testSubmitExam() {
        Submission submission = new Submission();
        submission.setStudentId(101L);
        submission.setExamId(202L);
        Submission started = submissionService.startSubmission(submission);

        Submission submitted = submissionService.submitExam(started.getId());

        assertNotNull(submitted);
        assertEquals(SubmissionStatus.SUBMITTED, submitted.getStatus());
        assertNotNull(submitted.getSubmittedAt());
        assertEquals(started.getId(), submitted.getId());
    }

    @Test
    @DisplayName("getSubmissionById should return matching submission when it exists")
    void testGetSubmissionByIdSuccess() {
        Submission submission = new Submission();
        submission.setStudentId(303L);
        submission.setExamId(404L);
        Submission saved = submissionService.startSubmission(submission);

        Submission found = submissionService.getSubmissionById(saved.getId());

        assertNotNull(found);
        assertEquals(saved.getId(), found.getId());
        assertEquals(303L, found.getStudentId());
        assertEquals(404L, found.getExamId());
    }

    @Test
    @DisplayName("getSubmissionById should throw ResourceNotFoundException for unknown ID")
    void testGetSubmissionByIdNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            submissionService.getSubmissionById(9999L);
        });
    }

    @Test
    @DisplayName("getSubmissionsByStudent should return list of submissions for student")
    void testGetSubmissionsByStudent() {
        Submission s1 = new Submission();
        s1.setStudentId(505L);
        s1.setExamId(1L);
        submissionService.startSubmission(s1);

        Submission s2 = new Submission();
        s2.setStudentId(505L);
        s2.setExamId(2L);
        submissionService.startSubmission(s2);

        List<Submission> list = submissionService.getSubmissionsByStudent(505L);
        assertNotNull(list);
        assertEquals(2, list.size());
    }

    @Test
    @DisplayName("getSubmissionsByExam should return list of submissions for exam")
    void testGetSubmissionsByExam() {
        Submission s1 = new Submission();
        s1.setStudentId(601L);
        s1.setExamId(888L);
        submissionService.startSubmission(s1);

        List<Submission> list = submissionService.getSubmissionsByExam(888L);
        assertNotNull(list);
        assertEquals(1, list.size());
        assertEquals(601L, list.get(0).getStudentId());
    }

    @Test
    @DisplayName("getEvaluationBySubmissionId should return evaluation from Feign client")
    void testGetEvaluationBySubmissionIdSuccess() {
        Submission submission = new Submission();
        submission.setStudentId(101L);
        submission.setExamId(202L);
        Submission saved = submissionService.startSubmission(submission);

        EvaluationResponseDto evalDto = new EvaluationResponseDto(
                1L, saved.getId(), 101L, 202L, 95.0, 100.0, "COMPLETED", LocalDateTime.now(), "Great job"
        );
        evaluationClient.stubEvaluation(saved.getId(), evalDto);

        EvaluationResponseDto result = submissionService.getEvaluationBySubmissionId(saved.getId());

        assertNotNull(result);
        assertEquals(saved.getId(), result.submissionId());
        assertEquals(95.0, result.totalScore());
        assertEquals("COMPLETED", result.status());
    }

    @Test
    @DisplayName("SubmissionResponse DTO mapping from entity should map correctly")
    void testSubmissionResponseDtoMapping() {
        Submission sub = new Submission();
        sub.setId(55L);
        sub.setStudentId(10L);
        sub.setExamId(20L);
        sub.setStatus(SubmissionStatus.IN_PROGRESS);
        LocalDateTime now = LocalDateTime.now();
        sub.setStartedAt(now);

        SubmissionResponse dto = SubmissionResponse.fromEntity(sub);
        assertEquals(55L, dto.id());
        assertEquals(10L, dto.studentId());
        assertEquals(20L, dto.examId());
        assertEquals(SubmissionStatus.IN_PROGRESS, dto.status());
        assertEquals(now, dto.startedAt());
    }

    // Simple test doubles (mocks) without needing external mock frameworks
    private static class MockSubmissionRepository implements SubmissionRepository {
        private final List<Submission> store = new ArrayList<>();
        private long idSeq = 1L;

        @Override
        public <S extends Submission> S save(S entity) {
            if (entity.getId() == null) {
                entity.setId(idSeq++);
            } else {
                store.removeIf(s -> s.getId().equals(entity.getId()));
            }
            store.add(entity);
            return entity;
        }

        @Override
        public Optional<Submission> findById(Long id) {
            return store.stream().filter(s -> s.getId().equals(id)).findFirst();
        }

        @Override
        public List<Submission> findByStudentId(Long studentId) {
            return store.stream().filter(s -> s.getStudentId().equals(studentId)).toList();
        }

        @Override
        public List<Submission> findByExamId(Long examId) {
            return store.stream().filter(s -> s.getExamId().equals(examId)).toList();
        }

        @Override
        public Optional<Submission> findByStudentIdAndExamId(Long studentId, Long examId) {
            return store.stream()
                    .filter(s -> s.getStudentId().equals(studentId) && s.getExamId().equals(examId))
                    .findFirst();
        }

        @Override
        public Optional<Submission> findTopByStudentIdAndExamIdOrderByIdDesc(Long studentId, Long examId) {
            return store.stream()
                    .filter(s -> s.getStudentId().equals(studentId) && s.getExamId().equals(examId))
                    .reduce((first, second) -> second);
        }

        @Override public List<Submission> findAll() { return new ArrayList<>(store); }
        @Override public List<Submission> findAllById(Iterable<Long> ids) { return List.of(); }
        @Override public long count() { return store.size(); }
        @Override public void deleteById(Long id) { store.removeIf(s -> s.getId().equals(id)); }
        @Override public void delete(Submission entity) { store.remove(entity); }
        @Override public void deleteAllById(Iterable<? extends Long> ids) { }
        @Override public void deleteAll(Iterable<? extends Submission> entities) { }
        @Override public void deleteAll() { store.clear(); }
        @Override public boolean existsById(Long id) { return findById(id).isPresent(); }
        @Override public <S extends Submission> List<S> saveAll(Iterable<S> entities) { return List.of(); }
        @Override public void flush() { }
        @Override public <S extends Submission> S saveAndFlush(S entity) { return save(entity); }
        @Override public <S extends Submission> List<S> saveAllAndFlush(Iterable<S> entities) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<Submission> entities) { }
        @Override public void deleteAllByIdInBatch(Iterable<Long> ids) { }
        @Override public void deleteAllInBatch() { }
        @Override public Submission getOne(Long id) { return findById(id).orElse(null); }
        @Override public Submission getById(Long id) { return findById(id).orElse(null); }
        @Override public Submission getReferenceById(Long id) { return findById(id).orElse(null); }
        @Override public <S extends Submission> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends Submission> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends Submission> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends Submission> Page<S> findAll(Example<S> example, Pageable pageable) { return null; }
        @Override public <S extends Submission> long count(Example<S> example) { return 0; }
        @Override public <S extends Submission> boolean exists(Example<S> example) { return false; }
        @Override public <S extends Submission, R> R findBy(Example<S> example, java.util.function.Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { return null; }
        @Override public List<Submission> findAll(Sort sort) { return List.of(); }
        @Override public Page<Submission> findAll(Pageable pageable) { return null; }
    }

    private static class MockEvaluationClient implements EvaluationClient {
        private final java.util.Map<Long, EvaluationResponseDto> map = new java.util.HashMap<>();

        public void stubEvaluation(Long submissionId, EvaluationResponseDto dto) {
            map.put(submissionId, dto);
        }

        @Override
        public EvaluationResponseDto getEvaluationBySubmissionId(Long submissionId) {
            return map.get(submissionId);
        }
    }
}
