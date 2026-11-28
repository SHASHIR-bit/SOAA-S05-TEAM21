package com.klef.ms.sdp.controller;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.klef.ms.sdp.dto.AnswerKeyResponse;
import com.klef.ms.sdp.dto.ExamRequest;
import com.klef.ms.sdp.dto.ExamResponse;
import com.klef.ms.sdp.dto.QuestionRequest;
import com.klef.ms.sdp.dto.QuestionResponse;
import com.klef.ms.sdp.service.ExamService;

@ExtendWith(MockitoExtension.class)
class ExamControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private ExamService examService;

    @InjectMocks
    private ExamController examController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(examController).build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("GET /exam/ should return service greeting")
    void home_shouldReturnGreeting() throws Exception {
        mockMvc.perform(get("/exam/"))
                .andExpect(status().isOk())
                .andExpect(content().string("Exam Service Project"));
    }

    @Test
    @DisplayName("POST /exam/add should create exam and return 201 Created")
    void saveExam_shouldReturnCreated() throws Exception {
        ExamRequest request = new ExamRequest();
        request.setTitle("DevOps Exam");
        request.setDescription("Docker & Kubernetes");
        request.setDuration(90);
        request.setTotalMarks(100);
        request.setStatus("ACTIVE");
        request.setCreatedBy(1L);

        ExamResponse response = ExamResponse.builder()
                .examId(10L)
                .title("DevOps Exam")
                .description("Docker & Kubernetes")
                .duration(90)
                .totalMarks(100)
                .status("ACTIVE")
                .build();

        when(examService.saveExam(any(ExamRequest.class))).thenReturn(response);

        mockMvc.perform(post("/exam/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.examId").value(10))
                .andExpect(jsonPath("$.title").value("DevOps Exam"))
                .andExpect(jsonPath("$.duration").value(90));
    }

    @Test
    @DisplayName("GET /exam/display/{examId} should return exam details")
    void getExamById_shouldReturnExam() throws Exception {
        ExamResponse response = ExamResponse.builder()
                .examId(5L)
                .title("Java Basics")
                .build();

        when(examService.getExamById(5L)).thenReturn(response);

        mockMvc.perform(get("/exam/display/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examId").value(5))
                .andExpect(jsonPath("$.title").value("Java Basics"));
    }

    @Test
    @DisplayName("POST /exam/{examId}/questions/add should create question and return 201 Created")
    void addQuestion_shouldReturnCreated() throws Exception {
        QuestionRequest qReq = new QuestionRequest();
        qReq.setQuestionText("What is Microservices?");
        qReq.setOptionA("Architecture");
        qReq.setOptionB("Framework");
        qReq.setOptionC("Library");
        qReq.setOptionD("Database");
        qReq.setCorrectOption("A");
        qReq.setMarks(10);

        QuestionResponse qRes = QuestionResponse.builder()
                .questionId(100L)
                .examId(5L)
                .questionText("What is Microservices?")
                .marks(10)
                .build();

        when(examService.saveQuestion(eq(5L), any(QuestionRequest.class))).thenReturn(qRes);

        mockMvc.perform(post("/exam/5/questions/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questionId").value(100))
                .andExpect(jsonPath("$.examId").value(5))
                .andExpect(jsonPath("$.marks").value(10));
    }

    @Test
    @DisplayName("GET /exam/{examId}/questions should return questions list")
    void getQuestionsByExamId_shouldReturnQuestions() throws Exception {
        QuestionResponse qRes = QuestionResponse.builder()
                .questionId(100L)
                .examId(5L)
                .questionText("What is Microservices?")
                .marks(10)
                .build();

        when(examService.getQuestionsByExamId(5L)).thenReturn(List.of(qRes));

        mockMvc.perform(get("/exam/5/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].questionId").value(100));
    }

    @Test
    @DisplayName("GET /exam/{examId}/answer-key with evaluation-service header should return answer key list")
    void getAnswerKey_withServiceHeader_shouldReturnAnswerKeys() throws Exception {
        AnswerKeyResponse key1 = AnswerKeyResponse.builder().questionId(1L).correctOption("A").marks(20).build();
        AnswerKeyResponse key2 = AnswerKeyResponse.builder().questionId(2L).correctOption("B").marks(20).build();

        when(examService.getAnswerKey(7L)).thenReturn(List.of(key1, key2));

        mockMvc.perform(get("/exam/7/answer-key")
                        .header("X-Service-Name", "evaluation-service"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].correctOption").value("A"))
                .andExpect(jsonPath("$[1].correctOption").value("B"));
    }
}
