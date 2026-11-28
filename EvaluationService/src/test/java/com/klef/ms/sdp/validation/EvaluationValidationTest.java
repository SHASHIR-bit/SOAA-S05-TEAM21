package com.klef.ms.sdp.validation;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.klef.ms.sdp.dto.AutoEvaluateRequest;
import com.klef.ms.sdp.dto.EvaluateSubmissionRequest;
import com.klef.ms.sdp.dto.StudentAnswerDto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class EvaluationValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.close();
        }
    }

    @Test
    @DisplayName("valid AutoEvaluateRequest should pass validation")
    void validAutoEvaluateRequest_shouldPass() {
        List<StudentAnswerDto> answers = List.of(
                new StudentAnswerDto(1L, "A"),
                new StudentAnswerDto(2L, "B")
        );
        AutoEvaluateRequest request = new AutoEvaluateRequest(10L, 101L, 202L, answers);

        Set<ConstraintViolation<AutoEvaluateRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("AutoEvaluateRequest with null IDs should produce violations")
    void autoEvaluateRequest_withNullIds_shouldProduceViolations() {
        AutoEvaluateRequest request = new AutoEvaluateRequest(null, null, null, List.of());

        Set<ConstraintViolation<AutoEvaluateRequest>> violations = validator.validate(request);
        assertThat(violations).hasSize(3);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("submissionId"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("studentId"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("examId"));
    }

    @Test
    @DisplayName("EvaluateSubmissionRequest with negative totalScore should violate @DecimalMin")
    void evaluateSubmissionRequest_withNegativeScore_shouldViolateMin() {
        EvaluateSubmissionRequest request = new EvaluateSubmissionRequest(
                1L, 2L, 3L, -5.0, 100.0, "Invalid score"
        );

        Set<ConstraintViolation<EvaluateSubmissionRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("totalScore"));
    }

    @Test
    @DisplayName("EvaluateSubmissionRequest with maxScore less than 1.0 should violate @DecimalMin")
    void evaluateSubmissionRequest_withLowMaxScore_shouldViolateMin() {
        EvaluateSubmissionRequest request = new EvaluateSubmissionRequest(
                1L, 2L, 3L, 0.0, 0.5, "Too low max score"
        );

        Set<ConstraintViolation<EvaluateSubmissionRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("maxScore"));
    }

    @Test
    @DisplayName("StudentAnswerDto with null questionId should violate @NotNull")
    void studentAnswerDto_withNullQuestionId_shouldViolate() {
        StudentAnswerDto answer = new StudentAnswerDto(null, "A");

        Set<ConstraintViolation<StudentAnswerDto>> violations = validator.validate(answer);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("questionId"));
    }
}
