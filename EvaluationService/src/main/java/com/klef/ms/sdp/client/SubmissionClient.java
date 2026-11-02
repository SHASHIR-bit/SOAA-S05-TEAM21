package com.klef.ms.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.ms.sdp.dto.SubmissionResponseDto;

// Spring Cloud LoadBalancer client-side load-balancing across SubmissionService instances registered with Eureka
@FeignClient(name = "SubmissionService")
public interface SubmissionClient {

    @GetMapping("/api/submissions/{id}")
    SubmissionResponseDto getSubmissionById(@PathVariable("id") Long id);
}
