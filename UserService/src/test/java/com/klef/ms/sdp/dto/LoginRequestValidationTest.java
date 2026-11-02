package com.klef.ms.sdp.dto;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginRequestValidationTest {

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

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    @Test
    @DisplayName("Valid login credentials should have no violations")
    void testValidLogin() {
        Set<ConstraintViolation<LoginRequest>> violations =
                validator.validate(loginRequest("admin@klef.edu.in", "admin123"));

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Login with improper email should be rejected")
    void testImproperEmail() {
        Set<ConstraintViolation<LoginRequest>> violations =
                validator.validate(loginRequest("admin.klef.edu.in", "admin123"));

        assertEquals(1, violations.size());
        assertEquals("Email format is wrong", violations.iterator().next().getMessage());
    }

    @Test
    @DisplayName("Login with blank password should be rejected")
    void testBlankPassword() {
        Set<ConstraintViolation<LoginRequest>> violations =
                validator.validate(loginRequest("admin@klef.edu.in", ""));

        assertEquals(1, violations.size());
        assertEquals("Password is required", violations.iterator().next().getMessage());
    }

    @Test
    @DisplayName("Login with no email and no password should report both")
    void testEmptyLogin() {
        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(new LoginRequest());

        assertEquals(2, violations.size());
    }
}
