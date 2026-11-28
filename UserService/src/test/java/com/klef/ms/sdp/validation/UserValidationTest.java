package com.klef.ms.sdp.validation;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.klef.ms.sdp.dto.LoginRequest;
import com.klef.ms.sdp.dto.UserRequest;
import com.klef.ms.sdp.enums.Roles;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class UserValidationTest {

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
    @DisplayName("valid UserRequest should produce zero constraint violations")
    void validUserRequest_shouldHaveNoViolations() {
        UserRequest request = new UserRequest();
        request.setName("John Doe");
        request.setEmail("john.doe@klef.edu");
        request.setPassword("strongPassword123");
        request.setRole(Roles.Student);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid-email", "user@", "@domain.com", "plaintext"})
    @DisplayName("UserRequest with malformed email should violate @Email constraint")
    void userRequest_withMalformedEmail_shouldProduceViolation(String badEmail) {
        UserRequest request = new UserRequest();
        request.setName("John Doe");
        request.setEmail(badEmail);
        request.setPassword("strongPassword123");
        request.setRole(Roles.Student);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("email"));
    }

    @Test
    @DisplayName("UserRequest with short password should violate @Size constraint")
    void userRequest_withShortPassword_shouldProduceViolation() {
        UserRequest request = new UserRequest();
        request.setName("John Doe");
        request.setEmail("john@klef.edu");
        request.setPassword("12345"); // less than 6
        request.setRole(Roles.Student);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("password"));
    }

    @Test
    @DisplayName("UserRequest with null role should violate @NotNull constraint")
    void userRequest_withNullRole_shouldProduceViolation() {
        UserRequest request = new UserRequest();
        request.setName("John Doe");
        request.setEmail("john@klef.edu");
        request.setPassword("pass1234");
        request.setRole(null);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("role"));
    }

    @Test
    @DisplayName("LoginRequest with blank email and blank password should produce violations")
    void loginRequest_withBlankFields_shouldProduceViolations() {
        LoginRequest request = new LoginRequest();
        request.setEmail("   ");
        request.setPassword("");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);
        assertThat(violations).hasSizeGreaterThanOrEqualTo(2);
    }
}
