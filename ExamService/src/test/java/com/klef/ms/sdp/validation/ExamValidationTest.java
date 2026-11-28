package com.klef.ms.sdp.validation;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.klef.ms.sdp.dto.ExamRequest;
import com.klef.ms.sdp.dto.QuestionRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ExamValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @org.junit.jupiter.api.AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.close();
        }
    }

    @Test
    @DisplayName("valid ExamRequest should have zero validation violations")
    void validExamRequest_shouldHaveNoViolations() {
        ExamRequest request = new ExamRequest();
        request.setTitle("Cloud Computing Exam");
        request.setDescription("Midterm test");
        request.setDuration(45);
        request.setTotalMarks(100);
        request.setStatus("ACTIVE");
        request.setCreatedBy(1L);

        Set<ConstraintViolation<ExamRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("ExamRequest with blank title and negative duration should fail validation")
    void examRequest_withBlankTitleAndNegativeDuration_shouldProduceViolations() {
        ExamRequest request = new ExamRequest();
        request.setTitle("   ");
        request.setDescription("Test");
        request.setDuration(-10);
        request.setTotalMarks(0);
        request.setStatus("");
        request.setCreatedBy(null);

        Set<ConstraintViolation<ExamRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("title"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("duration"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("totalMarks"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("status"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("createdBy"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "B", "C", "D", "a", "b", "c", "d"})
    @DisplayName("QuestionRequest with valid correctOption (A/B/C/D) should pass validation")
    void questionRequest_withValidCorrectOption_shouldPass(String option) {
        QuestionRequest request = new QuestionRequest();
        request.setQuestionText("What is Spring Boot?");
        request.setOptionA("Framework");
        request.setOptionB("IDE");
        request.setOptionC("Language");
        request.setOptionD("Database");
        request.setCorrectOption(option);
        request.setMarks(5);

        Set<ConstraintViolation<QuestionRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"E", "Z", "1", "AB", "True", "@"})
    @DisplayName("QuestionRequest with invalid correctOption should violate pattern constraint")
    void questionRequest_withInvalidCorrectOption_shouldViolatePattern(String invalidOption) {
        QuestionRequest request = new QuestionRequest();
        request.setQuestionText("What is Spring Boot?");
        request.setOptionA("Framework");
        request.setOptionB("IDE");
        request.setOptionC("Language");
        request.setOptionD("Database");
        request.setCorrectOption(invalidOption);
        request.setMarks(5);

        Set<ConstraintViolation<QuestionRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("correctOption")
                && v.getMessage().contains("must be A, B, C, or D"));
    }

    @Test
    @DisplayName("QuestionRequest with blank fields should produce mandatory field violations")
    void questionRequest_withBlankFields_shouldViolate() {
        QuestionRequest request = new QuestionRequest();
        request.setQuestionText("");
        request.setOptionA("");
        request.setOptionB("");
        request.setOptionC("");
        request.setOptionD("");
        request.setCorrectOption("");
        request.setMarks(-5);

        Set<ConstraintViolation<QuestionRequest>> violations = validator.validate(request);
        assertThat(violations.size()).isGreaterThanOrEqualTo(6);
    }
}
