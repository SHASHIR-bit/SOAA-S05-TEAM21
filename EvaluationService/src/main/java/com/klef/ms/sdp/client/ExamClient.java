package com.klef.ms.sdp.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import com.klef.ms.sdp.dto.AnswerKeyResponseDto;

@FeignClient(name = "exam-service")
public interface ExamClient {

    @GetMapping("/exam/{examId}/answer-key")
    List<AnswerKeyResponseDto> getAnswerKey(
            @PathVariable("examId") Long examId,
            @RequestHeader(value = "X-Service-Name", defaultValue = "evaluation-service") String serviceName
    );
}
