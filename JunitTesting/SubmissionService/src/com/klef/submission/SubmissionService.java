package com.klef.submission;

public class SubmissionService {

    public boolean validateSubmissionDetails(SubmissionRequest request) {
        if (request == null) {
            return false;
        }
        if (request.getSubmissionId() <= 0) {
            return false;
        }
        if (request.getStudentId() <= 0) {
            return false;
        }
        if (request.getExamId() <= 0) {
            return false;
        }
        if (request.getStudentName() == null || request.getStudentName().isBlank()) {
            return false;
        }
        if (request.getTotalQuestions() <= 0) {
            return false;
        }
        if (request.getAttemptedQuestions() < 0 || request.getAttemptedQuestions() > request.getTotalQuestions()) {
            return false;
        }
        return true;
    }

    public String processSubmission(SubmissionRequest request) {
        if (!validateSubmissionDetails(request)) {
            return "Submission Failed";
        }
        request.setStatus("SUBMITTED");
        return "Submission Successful";
    }

    public double calculateCompletionRate(int attempted, int total) {
        if (total <= 0) {
            throw new IllegalArgumentException("Total questions must be greater than zero");
        }
        if (attempted < 0 || attempted > total) {
            throw new IllegalArgumentException("Attempted questions must be between 0 and total questions");
        }
        return ((double) attempted / total) * 100.0;
    }

    public boolean isPassingAttempt(int attempted, int total) {
        return calculateCompletionRate(attempted, total) >= 50.0;
    }
}
