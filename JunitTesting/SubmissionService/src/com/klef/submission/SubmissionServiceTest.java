package com.klef.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubmissionServiceTest {

    private SubmissionService submissionService;

    @BeforeAll
    static void beforeAll() {
        System.out.println("***** Submission Service JUnit Testing Started *****");
    }

    @BeforeEach
    void setup() {
        System.out.println("*** Before Each Testcase ***");
        submissionService = new SubmissionService();
    }

    // 1. Valid Submission
    @Test
    void testcase1() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, "Alice", "IN_PROGRESS", 10, 8);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Successful", result);
        assertEquals("SUBMITTED", request.getStatus());
    }

    // 2. Null Submission Request
    @Test
    void testcase2() {
        String result = submissionService.processSubmission(null);
        assertEquals("Submission Failed", result);
    }

    // 3. Zero or Negative Submission ID
    @Test
    void testcase3() {
        SubmissionRequest request = new SubmissionRequest(0, 101, 201, "Alice", "IN_PROGRESS", 10, 8);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 4. Invalid Student ID
    @Test
    void testcase4() {
        SubmissionRequest request = new SubmissionRequest(1, -1, 201, "Alice", "IN_PROGRESS", 10, 8);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 5. Invalid Exam ID
    @Test
    void testcase5() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 0, "Alice", "IN_PROGRESS", 10, 8);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 6. Missing or Blank Student Name
    @Test
    void testcase6() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, "   ", "IN_PROGRESS", 10, 8);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 7. Null Student Name
    @Test
    void testcase7() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, null, "IN_PROGRESS", 10, 8);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 8. Total Questions Less Than or Equal to Zero
    @Test
    void testcase8() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, "Alice", "IN_PROGRESS", 0, 0);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 9. Negative Attempted Questions
    @Test
    void testcase9() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, "Alice", "IN_PROGRESS", 10, -2);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 10. Attempted Questions Exceeding Total Questions
    @Test
    void testcase10() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, "Alice", "IN_PROGRESS", 10, 15);
        String result = submissionService.processSubmission(request);
        assertEquals("Submission Failed", result);
    }

    // 11. Calculate Completion Rate - Success
    @Test
    void testcase11() {
        double rate = submissionService.calculateCompletionRate(8, 10);
        assertEquals(80.0, rate);
    }

    // 12. Calculate Completion Rate - Zero Total Questions Exception
    @Test
    void testcase12() {
        assertThrows(IllegalArgumentException.class, () -> {
            submissionService.calculateCompletionRate(5, 0);
        });
    }

    // 13. Calculate Completion Rate - Attempted Out of Range Exception
    @Test
    void testcase13() {
        assertThrows(IllegalArgumentException.class, () -> {
            submissionService.calculateCompletionRate(12, 10);
        });
    }

    // 14. Passing Attempt - True
    @Test
    void testcase14() {
        boolean passed = submissionService.isPassingAttempt(6, 10);
        assertTrue(passed);
    }

    // 15. Passing Attempt - False
    @Test
    void testcase15() {
        boolean passed = submissionService.isPassingAttempt(3, 10);
        assertFalse(passed);
    }

    // 16. Direct Details Validation - True
    @Test
    void testcase16() {
        SubmissionRequest request = new SubmissionRequest(1, 101, 201, "Bob", "IN_PROGRESS", 20, 18);
        assertNotNull(request);
        assertTrue(submissionService.validateSubmissionDetails(request));
    }
}
