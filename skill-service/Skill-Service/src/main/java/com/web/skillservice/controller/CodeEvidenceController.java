package com.web.skillservice.controller;

import com.web.skillservice.dto.CodeEvidenceResponse;
import com.web.skillservice.service.CodeEvidenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Retrieval endpoints for {@code CodeEvidence}.
 *
 * <p><strong>Security requirement:</strong> The {@code /api/v1/internal/**} endpoints are for
 * development use only in Phase 2 and <strong>must</strong> be protected with service-to-service
 * authentication (e.g., internal mTLS/JWT/API Gateway policy) before deployment.
 */
@RestController
@RequiredArgsConstructor
public class CodeEvidenceController {

    private final CodeEvidenceService codeEvidenceService;

    @GetMapping("/api/v1/internal/code-evidence/{evidenceId}")
    public ResponseEntity<CodeEvidenceResponse> getEvidenceById(@PathVariable UUID evidenceId) {
        return ResponseEntity.ok(codeEvidenceService.getEvidenceById(evidenceId));
    }

    @GetMapping("/api/v1/users/{userId}/skills/{skillId}/evidence")
    public ResponseEntity<List<CodeEvidenceResponse>> getEvidenceForUserSkill(
        @PathVariable UUID userId,
        @PathVariable UUID skillId
    ) {
        return ResponseEntity.ok(codeEvidenceService.getEvidenceForUserSkill(userId, skillId));
    }

    @GetMapping("/api/v1/internal/commits/{commitId}/evidence")
    public ResponseEntity<List<CodeEvidenceResponse>> getEvidenceByCommitId(@PathVariable UUID commitId) {
        return ResponseEntity.ok(codeEvidenceService.getEvidenceByCommitId(commitId));
    }
}
