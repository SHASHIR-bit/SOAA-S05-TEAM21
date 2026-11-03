package com.klef.evaluation;

public class EvaluationService {

    public boolean validateEvaluationDetails(EvaluationRequest request) {
        if (request == null) {
            return false;
        }
        if (request.getEvaluationId() <= 0) {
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
        if (request.getMaxScore() <= 0) {
            return false;
        }
        if (request.getTotalScore() < 0 || request.getTotalScore() > request.getMaxScore()) {
            return false;
        }
        return true;
    }

    public String processEvaluation(EvaluationRequest request) {
        if (!validateEvaluationDetails(request)) {
            return "Evaluation Failed";
        }
        return "Evaluation Successful";
    }

    public double calculatePercentage(double totalScore, double maxScore) {
        if (maxScore <= 0) {
            throw new IllegalArgumentException("Max score must be greater than zero");
        }
        if (totalScore < 0 || totalScore > maxScore) {
            throw new IllegalArgumentException("Total score must be between 0 and max score");
        }
        return (totalScore / maxScore) * 100.0;
    }

    public String calculateGrade(double totalScore, double maxScore) {
        double percentage = calculatePercentage(totalScore, maxScore);
        if (percentage >= 90.0) {
            return "A+";
        } else if (percentage >= 80.0) {
            return "A";
        } else if (percentage >= 70.0) {
            return "B";
        } else if (percentage >= 60.0) {
            return "C";
        } else if (percentage >= 40.0) {
            return "D";
        } else {
            return "F";
        }
    }

    public boolean isPassed(double totalScore, double maxScore) {
        return calculatePercentage(totalScore, maxScore) >= 40.0;
    }
}
