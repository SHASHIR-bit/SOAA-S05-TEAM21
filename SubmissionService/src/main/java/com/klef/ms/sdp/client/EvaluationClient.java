package com.klef.ms.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.ms.sdp.dto.EvaluationResponseDto;

@FeignClient(name = "EvaluationService")
public interface EvaluationClient {

    @GetMapping("/api/evaluations/submission/{submissionId}")
    EvaluationResponseDto getEvaluationBySubmissionId(@PathVariable("submissionId") Long submissionId);
}
