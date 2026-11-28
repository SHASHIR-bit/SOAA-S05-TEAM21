package com.klef.exam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExamServiceTest {

    private ExamService examService;

    @BeforeAll
    static void beforeAll() {
        System.out.println("***** Exam Service JUnit Testing Started *****");
    }

    @BeforeEach
    void setup() {
        System.out.println("*** Before Each Testcase ***");
        examService = new ExamService();
    }

    // 1. Valid Exam Creation
    @Test
    void testcase1() {
        ExamRequest exam = new ExamRequest(1L, "Midterm Exam", "Software Architecture", 60, 100, "INACTIVE", 101L);
        String result = examService.createExam(exam);
        assertEquals("Exam Created Successfully", result);
        assertEquals("ACTIVE", exam.getStatus());
    }

    // 2. Exam Creation with Blank Title
    @Test
    void testcase2() {
        ExamRequest exam = new ExamRequest(2L, "  ", "Description", 60, 100, "INACTIVE", 101L);
        String result = examService.createExam(exam);
        assertEquals("Exam Creation Failed", result);
    }

    // 3. Exam Creation with Zero or Negative Duration
    @Test
    void testcase3() {
        ExamRequest exam = new ExamRequest(3L, "Final Exam", "Description", -30, 100, "INACTIVE", 101L);
        String result = examService.createExam(exam);
        assertEquals("Exam Creation Failed", result);
    }

    // 4. Null Exam Request
    @Test
    void testcase4() {
        String result = examService.createExam(null);
        assertEquals("Exam Creation Failed", result);
    }

    // 5. Active Status Verification
    @Test
    void testcase5() {
        ExamRequest exam = new ExamRequest(4L, "Quiz 1", "Desc", 30, 50, "ACTIVE", 101L);
        assertTrue(examService.isExamActive(exam));

        exam.setStatus("INACTIVE");
        assertFalse(examService.isExamActive(exam));
    }

    // 6. Calculate Marks Per Question - Success & Divide By Zero
    @Test
    void testcase6() {
        int marks = examService.calculateMarksPerQuestion(100, 5);
        assertEquals(20, marks);

        assertThrows(IllegalArgumentException.class, () -> {
            examService.calculateMarksPerQuestion(100, 0);
        });
    }
}

