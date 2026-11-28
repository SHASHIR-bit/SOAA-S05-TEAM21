package com.klef.ms.sdp.ai.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.klef.ms.sdp.ai.dto.ExamRequest;
import com.klef.ms.sdp.ai.dto.ExamResponse;
import com.klef.ms.sdp.ai.dto.QuestionRequest;
import com.klef.ms.sdp.ai.dto.QuestionResponse;

@FeignClient(name = "exam-service")
public interface ExamServiceClient {

    @PostMapping("/exam/add")
    ExamResponse saveExam(@RequestBody ExamRequest request);

    @PostMapping("/exam/{examId}/questions/add")
    QuestionResponse saveQuestion(@PathVariable("examId") Long examId, @RequestBody QuestionRequest request);
}
