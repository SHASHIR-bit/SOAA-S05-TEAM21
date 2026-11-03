package com.klef.evaluation;

public class EvaluationRequest {
    private int evaluationId;
    private int submissionId;
    private int studentId;
    private int examId;
    private double totalScore;
    private double maxScore;

    public EvaluationRequest() {
    }

    public EvaluationRequest(int evaluationId, int submissionId, int studentId, int examId, double totalScore, double maxScore) {
        this.evaluationId = evaluationId;
        this.submissionId = submissionId;
        this.studentId = studentId;
        this.examId = examId;
        this.totalScore = totalScore;
        this.maxScore = maxScore;
    }

    public int getEvaluationId() {
        return evaluationId;
    }

    public void setEvaluationId(int evaluationId) {
        this.evaluationId = evaluationId;
    }

    public int getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(int submissionId) {
        this.submissionId = submissionId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getExamId() {
        return examId;
    }

    public void setExamId(int examId) {
        this.examId = examId;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(double totalScore) {
        this.totalScore = totalScore;
    }

    public double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(double maxScore) {
        this.maxScore = maxScore;
    }
}
