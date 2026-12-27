package com.web.skillservice.controller;

import com.web.skillservice.dto.CodeEvidenceResponse;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.exception.GlobalExceptionHandler;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.service.CodeEvidenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CodeEvidenceControllerTests {

    @Mock
    private CodeEvidenceService codeEvidenceService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CodeEvidenceController(codeEvidenceService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private CodeEvidenceResponse sampleEvidence(UUID evidenceId, UUID commitId, UUID skillId) {
        CodeEvidenceResponse response = new CodeEvidenceResponse();
        response.setEvidenceId(evidenceId);
        response.setCommitId(commitId);
        response.setSkillId(skillId);
        response.setSkillName("Java");
        response.setFilePath("src/main/java/App.java");
        response.setEvidenceType(EvidenceType.CLASS_IMPLEMENTATION);
        response.setEvidenceDescription("Implemented Spring service");
        response.setConfidenceScore(0.91f);
        response.setVerifiedAt(LocalDateTime.now());
        return response;
    }

    @Test
    void codeEvidenceEndpointsReturnExpectedStatusesAndPayloads() throws Exception {
        UUID evidenceId = UUID.randomUUID();
        UUID commitId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        CodeEvidenceResponse evidence = sampleEvidence(evidenceId, commitId, skillId);

        when(codeEvidenceService.getEvidenceById(evidenceId)).thenReturn(evidence);
        when(codeEvidenceService.getEvidenceForUserSkill(userId, skillId)).thenReturn(List.of(evidence));
        when(codeEvidenceService.getEvidenceByCommitId(commitId)).thenReturn(List.of(evidence));

        mockMvc.perform(get("/api/v1/internal/code-evidence/{evidenceId}", evidenceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.evidenceId").value(evidenceId.toString()))
            .andExpect(jsonPath("$.skillName").value("Java"))
            .andExpect(jsonPath("$.evidenceType").value("CLASS_IMPLEMENTATION"));

        mockMvc.perform(get("/api/v1/users/{userId}/skills/{skillId}/evidence", userId, skillId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].commitId").value(commitId.toString()));

        mockMvc.perform(get("/api/v1/internal/commits/{commitId}/evidence", commitId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].evidenceId").value(evidenceId.toString()));

        UUID missingId = UUID.randomUUID();
        when(codeEvidenceService.getEvidenceById(missingId))
            .thenThrow(new ResourceNotFoundException("Not found"));
        mockMvc.perform(get("/api/v1/internal/code-evidence/{evidenceId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/internal/commits/not-a-uuid/evidence"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }
}
