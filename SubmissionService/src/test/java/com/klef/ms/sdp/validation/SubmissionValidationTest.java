package com.klef.ms.sdp.validation;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.klef.ms.sdp.dto.StartSubmissionRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class SubmissionValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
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
    @DisplayName("valid StartSubmissionRequest should produce zero violations")
    void validStartSubmissionRequest_shouldHaveNoViolations() {
        StartSubmissionRequest request = new StartSubmissionRequest(101L, 202L);
        Set<ConstraintViolation<StartSubmissionRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("StartSubmissionRequest with null studentId or examId should fail validation")
    void startSubmissionRequest_withNullIds_shouldProduceViolations() {
        StartSubmissionRequest request = new StartSubmissionRequest(null, null);
        Set<ConstraintViolation<StartSubmissionRequest>> violations = validator.validate(request);

        assertThat(violations).hasSize(2);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("studentId"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("examId"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, -100L, 0L})
    @DisplayName("StartSubmissionRequest with non-positive IDs should violate @Positive constraint")
    void startSubmissionRequest_withNonPositiveIds_shouldViolatePositive(long nonPositive) {
        StartSubmissionRequest request = new StartSubmissionRequest(nonPositive, 10L);
        Set<ConstraintViolation<StartSubmissionRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("studentId")
                && v.getMessage().contains("positive"));
    }
}
