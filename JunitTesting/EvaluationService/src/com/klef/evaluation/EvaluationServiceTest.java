package com.klef.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EvaluationServiceTest {

    private EvaluationService evaluationService;

    @BeforeAll
    static void beforeAll() {
        System.out.println("***** Evaluation Service JUnit Testing Started *****");
    }

    @BeforeEach
    void setup() {
        System.out.println("*** Before Each Testcase ***");
        evaluationService = new EvaluationService();
    }

    // 1. Valid Evaluation
    @Test
    void testcase1() {
        EvaluationRequest request = new EvaluationRequest(1, 10, 101, 201, 85.0, 100.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Successful", result);
    }

    // 2. Null Evaluation Request
    @Test
    void testcase2() {
        String result = evaluationService.processEvaluation(null);
        assertEquals("Evaluation Failed", result);
    }

    // 3. Negative Score
    @Test
    void testcase3() {
        EvaluationRequest request = new EvaluationRequest(1, 10, 101, 201, -15.0, 100.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Failed", result);
    }

    // 4. Score Exceeding Max Score
    @Test
    void testcase4() {
        EvaluationRequest request = new EvaluationRequest(1, 10, 101, 201, 105.0, 100.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Failed", result);
    }

    // 5. Zero Max Score
    @Test
    void testcase5() {
        EvaluationRequest request = new EvaluationRequest(1, 10, 101, 201, 50.0, 0.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Failed", result);
    }

    // 6. Zero or Negative Submission ID
    @Test
    void testcase6() {
        EvaluationRequest request = new EvaluationRequest(1, 0, 101, 201, 85.0, 100.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Failed", result);
    }

    // 7. Zero or Negative Student ID
    @Test
    void testcase7() {
        EvaluationRequest request = new EvaluationRequest(1, 10, -5, 201, 85.0, 100.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Failed", result);
    }

    // 8. Zero or Negative Exam ID
    @Test
    void testcase8() {
        EvaluationRequest request = new EvaluationRequest(1, 10, 101, 0, 85.0, 100.0);
        String result = evaluationService.processEvaluation(request);
        assertEquals("Evaluation Failed", result);
    }

    // 9. Percentage Calculation - Success
    @Test
    void testcase9() {
        double percentage = evaluationService.calculatePercentage(75.0, 100.0);
        assertEquals(75.0, percentage);
    }

    // 10. Percentage Calculation - Divide by Zero Exception
    @Test
    void testcase10() {
        assertThrows(IllegalArgumentException.class, () -> {
            evaluationService.calculatePercentage(50.0, 0.0);
        });
    }

    // 11. Percentage Calculation - Score Exceeding Exception
    @Test
    void testcase11() {
        assertThrows(IllegalArgumentException.class, () -> {
            evaluationService.calculatePercentage(120.0, 100.0);
        });
    }

    // 12. Grade Calculation - A+
    @Test
    void testcase12() {
        String grade = evaluationService.calculateGrade(95.0, 100.0);
        assertEquals("A+", grade);
    }

    // 13. Grade Calculation - A
    @Test
    void testcase13() {
        String grade = evaluationService.calculateGrade(82.0, 100.0);
        assertEquals("A", grade);
    }

    // 14. Grade Calculation - B
    @Test
    void testcase14() {
        String grade = evaluationService.calculateGrade(72.0, 100.0);
        assertEquals("B", grade);
    }

    // 15. Grade Calculation - C
    @Test
    void testcase15() {
        String grade = evaluationService.calculateGrade(64.0, 100.0);
        assertEquals("C", grade);
    }

    // 16. Grade Calculation - D (Passing)
    @Test
    void testcase16() {
        String grade = evaluationService.calculateGrade(45.0, 100.0);
        assertEquals("D", grade);
    }

    // 17. Grade Calculation - F (Fail)
    @Test
    void testcase17() {
        String grade = evaluationService.calculateGrade(30.0, 100.0);
        assertEquals("F", grade);
    }

    // 18. Pass Status - True
    @Test
    void testcase18() {
        assertTrue(evaluationService.isPassed(50.0, 100.0));
    }

    // 19. Pass Status - False
    @Test
    void testcase19() {
        assertFalse(evaluationService.isPassed(35.0, 100.0));
    }

    // 20. Direct Details Validation - True
    @Test
    void testcase20() {
        EvaluationRequest request = new EvaluationRequest(1, 10, 101, 201, 90.0, 100.0);
        assertNotNull(request);
        assertTrue(evaluationService.validateEvaluationDetails(request));
    }
}
