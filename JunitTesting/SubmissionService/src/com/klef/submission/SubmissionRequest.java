package com.klef.submission;

public class SubmissionRequest {
    private int submissionId;
    private int studentId;
    private int examId;
    private String studentName;
    private String status;
    private int totalQuestions;
    private int attemptedQuestions;

    public SubmissionRequest() {
    }

    public SubmissionRequest(int submissionId, int studentId, int examId, String studentName, String status, int totalQuestions, int attemptedQuestions) {
        this.submissionId = submissionId;
        this.studentId = studentId;
        this.examId = examId;
        this.studentName = studentName;
        this.status = status;
        this.totalQuestions = totalQuestions;
        this.attemptedQuestions = attemptedQuestions;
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

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public int getAttemptedQuestions() {
        return attemptedQuestions;
    }

    public void setAttemptedQuestions(int attemptedQuestions) {
        this.attemptedQuestions = attemptedQuestions;
    }
}
