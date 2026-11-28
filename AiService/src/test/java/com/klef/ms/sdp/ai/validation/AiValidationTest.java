package com.klef.ms.sdp.ai.validation;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.klef.ms.sdp.ai.dto.AiGenerateExamRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class AiValidationTest {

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
    @DisplayName("valid AiGenerateExamRequest should pass validation")
    void validRequest_shouldPass() {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("Docker & Kubernetes")
                .numberOfQuestions(10)
                .difficulty("Medium")
                .durationMinutes(45)
                .totalMarks(100)
                .build();

        Set<ConstraintViolation<AiGenerateExamRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("AiGenerateExamRequest with blank topic should violate @NotBlank")
    void blankTopic_shouldViolate() {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("   ")
                .numberOfQuestions(5)
                .build();

        Set<ConstraintViolation<AiGenerateExamRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("topic"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 51, 100})
    @DisplayName("AiGenerateExamRequest with invalid question counts should violate @Min/@Max")
    void invalidQuestionCounts_shouldViolate(int count) {
        AiGenerateExamRequest request = AiGenerateExamRequest.builder()
                .topic("Software Architecture")
                .numberOfQuestions(count)
                .build();

        Set<ConstraintViolation<AiGenerateExamRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("numberOfQuestions"));
    }
}
