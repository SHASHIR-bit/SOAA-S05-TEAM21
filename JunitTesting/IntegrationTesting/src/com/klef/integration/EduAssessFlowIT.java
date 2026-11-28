package com.klef.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * End-to-end integration tests for EduAssess, run against the real services through the API Gateway.
 *
 * Needs Eureka, UserService, ExamService, SubmissionService, EvaluationService and APIGateway running,
 * plus an existing instructor account (public sign-up only creates students):
 *   mvn test -Dadmin.email=... -Dadmin.password=...
 * When the gateway is not reachable or no instructor is given, every test is skipped, not failed.
 *
 * Each run creates its own users and exam (unique emails) and deletes them at the end.
 * Submissions and evaluations have no delete endpoint, so those rows stay in the database.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("EduAssess end-to-end flow through the API Gateway")
class EduAssessFlowIT {

    private final GatewayClient api = new GatewayClient(System.getProperty("gateway.url", "http://localhost:9090"));

    private final String runId = UUID.randomUUID().toString().substring(0, 8);
    private final String password = "It-" + UUID.randomUUID().toString().substring(0, 12);
    private final String studentEmail = "it.student." + runId + "@example.com";
    private final String otherStudentEmail = "it.other." + runId + "@example.com";
    private final String adminEmail = "it.admin." + runId + "@example.com";

    private Long studentId, otherStudentId, adminId, examId, q1Id, q2Id, submissionId, evaluationId;
    private String studentToken, otherStudentToken, adminToken, bootstrapToken;
    private Long draftExamId;

    @BeforeAll
    void gatewayMustBeUp() {
        assumeTrue(api.isUp(), "API Gateway not reachable; start all services to run integration tests");
        String email = System.getProperty("admin.email", ""), pw = System.getProperty("admin.password", "");
        assumeTrue(!email.isBlank() && !pw.isBlank(), "pass -Dadmin.email and -Dadmin.password of an existing instructor");
        bootstrapToken = login(email, pw).get("token").asText();
    }

    // ---------------------------------------------------------------- registration & login

    @Test
    @Order(1)
    @DisplayName("Students sign up publicly; only an instructor can create an instructor")
    void registerUsers() {
        studentId = register("IT Student", studentEmail, "Student", null);
        otherStudentId = register("IT Other Student", otherStudentEmail, "Student", null);

        var selfPromote = api.call("POST", "/user/createUser", userBody("Sneaky", "it.sneaky." + runId + "@example.com", "Admin"), null);
        assertEquals(403, selfPromote.status(), selfPromote.toString());
        assertEquals("Only an instructor can create instructor accounts", selfPromote.json().get("message").asText());

        adminId = register("IT Admin", adminEmail, "Admin", bootstrapToken);
    }

    @Test
    @Order(2)
    @DisplayName("Registering the same email twice is rejected with 409")
    void duplicateEmailRejected() {
        var res = api.call("POST", "/user/createUser", userBody("Dup", studentEmail, "Student"), null);
        assertEquals(409, res.status(), res.toString());
    }

    @Test
    @Order(3)
    @DisplayName("Invalid registration body is rejected with 400 and field errors")
    void invalidRegistrationRejected() {
        var res = api.call("POST", "/user/createUser",
                Map.of("name", "", "email", "not-an-email", "password", "1", "role", "Student"), null);
        assertEquals(400, res.status(), res.toString());
        assertTrue(res.json().has("email"), "expected a field error for email: " + res);
    }

    @Test
    @Order(4)
    @DisplayName("Login returns a JWT carrying the user's role and id")
    void loginReturnsJwt() {
        JsonNode student = login(studentEmail, password);
        studentToken = student.get("token").asText();
        assertEquals("Student", student.get("role").asText());
        assertEquals(studentId, student.get("id").asLong());
        assertEquals(3, studentToken.split("\\.").length, "token should be a three-part JWT");
        JsonNode claims = jwtClaims(studentToken);
        assertEquals("ROLE_Student", claims.get("role").asText());
        assertEquals(studentId, claims.get("uid").asLong(), "token should carry the user id");

        otherStudentToken = login(otherStudentEmail, password).get("token").asText();
        adminToken = login(adminEmail, password).get("token").asText();
    }

    @Test
    @Order(5)
    @DisplayName("Wrong password and unknown email both get 401")
    void badCredentialsRejected() {
        assertEquals(401, api.call("POST", "/user/login", Map.of("email", studentEmail, "password", "wrong-pass"), null).status());
        assertEquals(401, api.call("POST", "/user/login", Map.of("email", "nobody." + runId + "@example.com", "password", password), null).status());
    }

    // ---------------------------------------------------------------- JWT & role-based access

    @Test
    @Order(10)
    @DisplayName("Protected endpoints need a token (401 without one)")
    void noTokenIsUnauthorized() {
        assertEquals(401, api.call("GET", "/exam/displayall", null, null).status());
        assertEquals(401, api.call("GET", "/api/submissions/student/" + studentId, null, null).status());
        assertEquals(401, api.call("GET", "/api/evaluations/student/" + studentId, null, null).status());
        assertEquals(401, api.call("GET", "/user/getAllUsers", null, null).status());
    }

    @Test
    @Order(11)
    @DisplayName("Tampered or garbage tokens are rejected with 401")
    void badTokensRejected() {
        String tampered = adminToken.substring(0, adminToken.length() - 2) + (adminToken.endsWith("A") ? "BB" : "AA");
        assertEquals(401, api.call("GET", "/exam/displayall", null, tampered).status());
        assertEquals(401, api.call("GET", "/exam/displayall", null, "abc.def.ghi").status());
    }

    @Test
    @Order(12)
    @DisplayName("A student token is refused on instructor endpoints (403)")
    void studentCannotUseAdminEndpoints() {
        assertEquals(403, api.call("GET", "/user/getAllUsers", null, studentToken).status());
        assertEquals(403, api.call("POST", "/exam/add", examBody(), studentToken).status());
        assertEquals(403, api.call("GET", "/api/evaluations/exam/1", null, studentToken).status());
    }

    @Test
    @Order(13)
    @DisplayName("An instructor token is refused on student-only endpoints (403)")
    void adminCannotStartExam() {
        var res = api.call("POST", "/api/submissions/start", Map.of("studentId", adminId, "examId", 1), adminToken);
        assertEquals(403, res.status(), res.toString());
    }

    // ---------------------------------------------------------------- exam set-up (instructor)

    @Test
    @Order(20)
    @DisplayName("Instructor creates an exam with two questions")
    void adminCreatesExam() {
        var exam = api.call("POST", "/exam/add", examBody(), adminToken);
        assertEquals(201, exam.status(), exam.toString());
        examId = exam.json().get("examId").asLong();

        q1Id = addQuestion("Which component registers services?", "Eureka", "B");
        q2Id = addQuestion("Which port does the gateway use?", "9090", "C");

        var questions = api.call("GET", "/exam/" + examId + "/questions", null, adminToken);
        assertEquals(200, questions.status(), questions.toString());
        assertEquals(2, questions.json().size());
    }

    @Test
    @Order(22)
    @DisplayName("Students cannot open the paper of an exam that is not Active")
    void draftExamIsClosed() {
        Map<String, Object> draft = new java.util.HashMap<>(examBody());
        draft.put("status", "DRAFT");
        var created = api.call("POST", "/exam/add", draft, adminToken);
        assertEquals(201, created.status(), created.toString());
        draftExamId = created.json().get("examId").asLong();

        var paper = api.call("GET", "/exam/" + draftExamId + "/paper", null, studentToken);
        assertEquals(403, paper.status(), paper.toString());
        assertEquals("This exam is not open yet", paper.json().get("message").asText());
        assertEquals(200, api.call("GET", "/exam/" + draftExamId + "/paper", null, adminToken).status());
    }

    @Test
    @Order(21)
    @DisplayName("Instructor reads the answer key directly; a student without the service header gets 403")
    void answerKeyAccess() {
        var key = api.call("GET", "/exam/" + examId + "/answer-key", null, adminToken);
        assertEquals(200, key.status(), key.toString());
        assertEquals(2, key.json().size());
        assertEquals("B", key.json().get(0).get("correctOption").asText());

        var denied = api.call("GET", "/exam/" + examId + "/answer-key", null, studentToken);
        assertEquals(403, denied.status(), denied.toString());
        assertEquals("Only instructors can view the answer key", denied.json().get("message").asText());

        // the old internal header no longer opens the key
        assertEquals(403, api.callWithHeader("GET", "/exam/" + examId + "/answer-key", studentToken, "X-Service-Name", "evaluation-service").status());
    }

    // ---------------------------------------------------------------- exam taking (student)

    @Test
    @Order(30)
    @DisplayName("Student sees the exam and a paper without the answer key")
    void studentReadsPaper() {
        var list = api.call("GET", "/exam/displayall", null, studentToken);
        assertEquals(200, list.status(), list.toString());
        boolean listed = false;
        for (JsonNode e : list.json()) {
            listed |= e.get("examId").asLong() == examId;
        }
        assertTrue(listed, "new exam should be in the student's list");

        var paper = api.call("GET", "/exam/" + examId + "/paper", null, studentToken);
        assertEquals(200, paper.status(), paper.toString());
        assertEquals(2, paper.json().size());
        for (JsonNode q : paper.json()) {
            assertFalse(q.hasNonNull("correctOption"), "paper must not reveal the answer key: " + q);
        }
    }

    @Test
    @Order(31)
    @DisplayName("Student starts and submits an attempt")
    void studentStartsAndSubmits() {
        var start = api.call("POST", "/api/submissions/start", Map.of("studentId", studentId, "examId", examId), studentToken);
        assertEquals(201, start.status(), start.toString());
        submissionId = start.json().get("id").asLong();
        assertEquals("IN_PROGRESS", start.json().get("status").asText());

        var submit = api.call("PUT", "/api/submissions/" + submissionId + "/submit", null, studentToken);
        assertEquals(200, submit.status(), submit.toString());
        assertEquals("SUBMITTED", submit.json().get("status").asText());
    }

    @Test
    @Order(33)
    @DisplayName("A student cannot start, submit, read or grade another student's attempt")
    void studentsAreIsolated() {
        assertEquals(403, api.call("POST", "/api/submissions/start", Map.of("studentId", studentId, "examId", examId), otherStudentToken).status());
        assertEquals(403, api.call("PUT", "/api/submissions/" + submissionId + "/submit", null, otherStudentToken).status());
        assertEquals(403, api.call("GET", "/api/submissions/" + submissionId, null, otherStudentToken).status());
        assertEquals(403, api.call("GET", "/api/submissions/student/" + studentId, null, otherStudentToken).status());

        Map<String, Object> body = Map.of("submissionId", submissionId, "studentId", otherStudentId, "examId", examId,
                "answers", List.of(Map.of("questionId", q1Id, "selectedOption", "B")));
        var res = api.call("POST", "/api/evaluations/auto", body, otherStudentToken);
        assertEquals(403, res.status(), "grading someone else's attempt must be refused: " + res);
    }

    @Test
    @Order(32)
    @DisplayName("Auto-grading scores the answers against the key (1 of 2 correct = 10/20)")
    void autoGrading() {
        Map<String, Object> body = Map.of(
                "submissionId", submissionId,
                "studentId", studentId,
                "examId", examId,
                "answers", List.of(
                        Map.of("questionId", q1Id, "selectedOption", "B"),   // correct
                        Map.of("questionId", q2Id, "selectedOption", "A"))); // wrong
        var res = api.call("POST", "/api/evaluations/auto", body, studentToken);
        assertEquals(201, res.status(), res.toString());

        JsonNode ev = res.json();
        evaluationId = ev.get("id").asLong();
        assertEquals(10.0, ev.get("totalScore").asDouble(), 0.001, res.toString());
        assertEquals(20.0, ev.get("maxScore").asDouble(), 0.001, res.toString());
        assertEquals("COMPLETED", ev.get("status").asText());
    }

    // ---------------------------------------------------------------- results & service-to-service calls

    @Test
    @Order(40)
    @DisplayName("Student reads the result directly and through SubmissionService -> EvaluationService (Feign)")
    void resultsAreConsistent() {
        var direct = api.call("GET", "/api/evaluations/submission/" + submissionId, null, studentToken);
        assertEquals(200, direct.status(), direct.toString());
        assertEquals(evaluationId, direct.json().get("id").asLong());

        var viaFeign = api.call("GET", "/api/submissions/" + submissionId + "/evaluation", null, studentToken);
        assertEquals(200, viaFeign.status(), viaFeign.toString());
        assertEquals(10.0, viaFeign.json().get("totalScore").asDouble(), 0.001);

        var history = api.call("GET", "/api/evaluations/student/" + studentId, null, studentToken);
        assertEquals(200, history.status(), history.toString());
        assertEquals(1, history.json().size(), "a new student has exactly one result");

        assertEquals(403, api.call("GET", "/api/evaluations/student/" + studentId, null, otherStudentToken).status());
        assertEquals(403, api.call("GET", "/api/evaluations/submission/" + submissionId, null, otherStudentToken).status());
        assertEquals(403, api.call("GET", "/api/submissions/" + submissionId + "/evaluation", null, otherStudentToken).status());
    }

    @Test
    @Order(41)
    @DisplayName("Instructor sees the graded submission for the exam")
    void adminSeesEvaluations() {
        var res = api.call("GET", "/api/evaluations/exam/" + examId, null, adminToken);
        assertEquals(200, res.status(), res.toString());
        assertEquals(1, res.json().size());
        assertEquals(studentId, res.json().get(0).get("studentId").asLong());
    }

    @Test
    @Order(42)
    @DisplayName("Grading a submission that does not exist is rejected")
    void gradingUnknownSubmissionFails() {
        Map<String, Object> body = Map.of("submissionId", 999_999_999L, "studentId", studentId, "examId", examId,
                "answers", List.of(Map.of("questionId", q1Id, "selectedOption", "B")));
        int status = api.call("POST", "/api/evaluations/auto", body, studentToken).status();
        assertTrue(status == 404 || status == 400, "expected 404/400, got " + status);
    }

    @Test
    @Order(50)
    @DisplayName("A malformed request body gets 400, not 500")
    void malformedBodyIsBadRequest() {
        // "duration" must be a number; the string makes the JSON unreadable for the server
        Map<String, Object> bad = Map.of("title", "t", "description", "d", "duration", "sixty",
                "totalMarks", 10, "status", "DRAFT", "createdBy", adminId);
        var res = api.call("POST", "/exam/add", bad, adminToken);
        assertEquals(400, res.status(), res.toString());
    }

    // ---------------------------------------------------------------- clean-up

    @AfterAll
    void cleanUp() {
        if (adminToken == null) {
            return;
        }
        for (Long id : new Long[] {examId, draftExamId}) {
            if (id != null) {
                api.call("DELETE", "/exam/delete/" + id, null, adminToken);
            }
        }
        for (Long id : new Long[] {studentId, otherStudentId}) {
            if (id != null) {
                api.call("DELETE", "/user/deleteUserById/" + id, null, adminToken);
            }
        }
        if (adminId != null) {
            api.call("DELETE", "/user/deleteUserById/" + adminId, null, adminToken);
        }
    }

    // ---------------------------------------------------------------- helpers

    private Long register(String name, String email, String role, String token) {
        var res = api.call("POST", "/user/createUser", userBody(name, email, role), token);
        assertEquals(200, res.status(), res.toString());
        assertEquals(role, res.json().get("role").asText());
        assertTrue(res.json().get("active").asBoolean());
        assertFalse(res.body().contains(password), "response must not echo the password");
        return res.json().get("id").asLong();
    }

    private JsonNode login(String email, String pw) {
        var res = api.call("POST", "/user/login", Map.of("email", email, "password", pw), null);
        assertEquals(200, res.status(), res.toString());
        assertNotNull(res.json().get("token"), res.toString());
        return res.json();
    }

    private static JsonNode jwtClaims(String token) {
        try {
            byte[] json = java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]);
            return GatewayClient.JSON.readTree(json);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, Object> userBody(String name, String email, String role) {
        return Map.of("name", name, "email", email, "password", password, "role", role);
    }

    private Map<String, Object> examBody() {
        return Map.of("title", "IT exam " + runId, "description", "Integration test exam",
                "duration", 30, "totalMarks", 20, "status", "ACTIVE", "createdBy", adminId == null ? 1 : adminId);
    }

    private Long addQuestion(String text, String correctText, String correctLetter) {
        Map<String, Object> body = Map.of("questionText", text,
                "optionA", "A option", "optionB", "B".equals(correctLetter) ? correctText : "B option",
                "optionC", "C".equals(correctLetter) ? correctText : "C option", "optionD", "D option",
                "correctOption", correctLetter, "marks", 10);
        var res = api.call("POST", "/exam/" + examId + "/questions/add", body, adminToken);
        assertEquals(201, res.status(), res.toString());
        return res.json().get("questionId").asLong();
    }
}
