package com.web.skillservice.controller;

import com.web.skillservice.dto.SkillAnalysisResultRequest;
import com.web.skillservice.dto.SkillAnalysisResultResponse;
import com.web.skillservice.service.SkillAnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal ingestion endpoint for AI analysis results.
 *
 * <p><strong>Not production-secure yet:</strong> Authentication and authorization are deferred to a
 * later integration phase. Protect {@code /api/v1/internal/**} with service-to-service auth
 * before deployment.
 */
@RestController
@RequestMapping("/api/v1/internal/skill-analysis-results")
@RequiredArgsConstructor
public class SkillAnalysisController {

    private final SkillAnalysisService skillAnalysisService;

    @PostMapping
    public ResponseEntity<SkillAnalysisResultResponse> ingestAnalysisResult(
        @Valid @RequestBody SkillAnalysisResultRequest request
    ) {
        SkillAnalysisResultResponse response = skillAnalysisService.ingestAnalysisResult(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
