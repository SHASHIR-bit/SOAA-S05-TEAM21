package com.klef.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    private UserService userService;

    @BeforeAll
    static void beforeAll() {
        System.out.println("***** User Service JUnit Testing Started *****");
    }

    @BeforeEach
    void setup() {
        System.out.println("*** Before Each Testcase ***");
        userService = new UserService();
    }

    // 1. Valid User Registration
    @Test
    void testcase1() {
        UserRequest user = new UserRequest(1L, "John Doe", "john@klef.edu", "password123", "Student", false);
        String result = userService.registerUser(user);
        assertEquals("Registration Successful", result);
        assertTrue(user.isActive());
    }

    // 2. Registration with Invalid Email
    @Test
    void testcase2() {
        UserRequest user = new UserRequest(2L, "Jane Doe", "invalid-email-format", "password123", "Faculty", false);
        String result = userService.registerUser(user);
        assertEquals("Registration Failed", result);
    }

    // 3. Registration with Short Password
    @Test
    void testcase3() {
        UserRequest user = new UserRequest(3L, "Bob", "bob@klef.edu", "123", "Student", false);
        String result = userService.registerUser(user);
        assertEquals("Registration Failed", result);
    }

    // 4. Null User Request
    @Test
    void testcase4() {
        String result = userService.registerUser(null);
        assertEquals("Registration Failed", result);
    }

    // 5. Successful User Authentication
    @Test
    void testcase5() {
        UserRequest user = new UserRequest(10L, "Admin User", "admin@klef.edu", "adminPass99", "Admin", true);
        boolean authenticated = userService.authenticate("admin@klef.edu", "adminPass99", user);
        assertTrue(authenticated);
    }

    // 6. Failed Authentication with Wrong Password
    @Test
    void testcase6() {
        UserRequest user = new UserRequest(10L, "Admin User", "admin@klef.edu", "adminPass99", "Admin", true);
        boolean authenticated = userService.authenticate("admin@klef.edu", "wrongPassword", user);
        assertFalse(authenticated);
    }

    // 7. Default Role Assignment
    @Test
    void testcase7() {
        String defaultRole = userService.assignDefaultRole("");
        assertEquals("Student", defaultRole);
    }
}

