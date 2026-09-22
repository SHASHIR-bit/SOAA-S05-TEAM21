package com.klef.ms.sdp.evaluation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.ms.sdp.evaluation.dto.SubmissionResponseDto;

// When Eureka is enabled, this resolves to "SubmissionService". For local testing without Eureka, we target port 9004 directly.
@FeignClient(name = "SubmissionService", url = "http://localhost:9004")
public interface SubmissionClient {

    @GetMapping("/api/submissions/{id}")
    SubmissionResponseDto getSubmissionById(@PathVariable("id") Long id);
}