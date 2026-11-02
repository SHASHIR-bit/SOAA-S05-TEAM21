package com.klef.ms.sdp.dto;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.klef.ms.sdp.enums.Roles;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private UserRequest validRequest() {
        UserRequest request = new UserRequest();
        request.setName("Ravi Kumar");
        request.setEmail("ravi.kumar@klef.edu.in");
        request.setPassword("secret123");
        request.setRole(Roles.Student);
        return request;
    }

    private boolean hasViolation(Set<ConstraintViolation<UserRequest>> violations, String field, String message) {
        return violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals(field) && v.getMessage().equals(message));
    }

    @Test
    @DisplayName("A fully valid user request should have no violations")
    void testValidRequest() {
        Set<ConstraintViolation<UserRequest>> violations = validator.validate(validRequest());
        assertTrue(violations.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = { "ravi.kumar", "ravi@@klef.edu", "@klef.edu", "ravi kumar@klef.edu", "ravi@" })
    @DisplayName("Improper email formats should be rejected")
    void testImproperEmail(String email) {
        UserRequest request = validRequest();
        request.setEmail(email);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);

        assertTrue(hasViolation(violations, "email", "Email format is wrong"));
    }

    @Test
    @DisplayName("Blank email should be rejected as required")
    void testBlankEmail() {
        UserRequest request = validRequest();
        request.setEmail("   ");

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);

        assertTrue(hasViolation(violations, "email", "Email is required"));
    }

    @Test
    @DisplayName("Blank name should be rejected")
    void testBlankName() {
        UserRequest request = validRequest();
        request.setName("");

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);

        assertEquals(1, violations.size());
        assertTrue(hasViolation(violations, "name", "Name is required"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "a", "12345", "abc" })
    @DisplayName("Passwords shorter than 6 characters should be rejected")
    void testShortPassword(String password) {
        UserRequest request = validRequest();
        request.setPassword(password);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);

        assertTrue(hasViolation(violations, "password", "Password should be atleast 6 characters long"));
    }

    @Test
    @DisplayName("Password of exactly 6 characters should be accepted")
    void testMinimumLengthPassword() {
        UserRequest request = validRequest();
        request.setPassword("123456");

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Missing role should be rejected")
    void testNullRole() {
        UserRequest request = validRequest();
        request.setRole(null);

        Set<ConstraintViolation<UserRequest>> violations = validator.validate(request);

        assertTrue(hasViolation(violations, "role", "Role is required"));
    }

    @Test
    @DisplayName("An empty request should report every required field")
    void testEmptyRequest() {
        Set<ConstraintViolation<UserRequest>> violations = validator.validate(new UserRequest());

        assertEquals(4, violations.size());
    }
}
