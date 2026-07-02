package com.upeu.assignment.client;

import com.upeu.assignment.config.AssignmentFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(
        name = "ms-review",
        url = "${serviya.clients.ms-review.url:}",
        configuration = AssignmentFeignConfig.class
)
public interface MsReviewClient {

    @GetMapping("/api/v1/reviews/tecnico/{tecnicoId}/reputacion")
    Map<String, Object> getReputacion(@PathVariable("tecnicoId") Long tecnicoId);
}
