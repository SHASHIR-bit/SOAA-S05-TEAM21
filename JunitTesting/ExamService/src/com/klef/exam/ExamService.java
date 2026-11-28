package com.klef.exam;

public class ExamService {

    public boolean validateExamDetails(ExamRequest request) {
        if (request == null) {
            return false;
        }
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            return false;
        }
        if (request.getDuration() == null || request.getDuration() <= 0) {
            return false;
        }
        if (request.getTotalMarks() == null || request.getTotalMarks() <= 0) {
            return false;
        }
        if (request.getCreatedBy() == null || request.getCreatedBy() <= 0) {
            return false;
        }
        return true;
    }

    public String createExam(ExamRequest request) {
        if (!validateExamDetails(request)) {
            return "Exam Creation Failed";
        }
        request.setStatus("ACTIVE");
        return "Exam Created Successfully";
    }

    public boolean isExamActive(ExamRequest request) {
        if (request == null || request.getStatus() == null) {
            return false;
        }
        return "ACTIVE".equalsIgnoreCase(request.getStatus());
    }

    public int calculateMarksPerQuestion(int totalMarks, int totalQuestions) {
        if (totalQuestions <= 0) {
            throw new IllegalArgumentException("Total questions must be greater than zero");
        }
        return totalMarks / totalQuestions;
    }
}

