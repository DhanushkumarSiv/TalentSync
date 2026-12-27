package com.web.skillservice.controller;

import com.web.skillservice.dto.SkillAnalysisResultRequest;
import com.web.skillservice.dto.SkillAnalysisResultResponse;
import com.web.skillservice.exception.GlobalExceptionHandler;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.service.SkillAnalysisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SkillAnalysisControllerTests {

    @Mock
    private SkillAnalysisService skillAnalysisService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SkillAnalysisController(skillAnalysisService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    void ingestEndpointReturns201AndMaps400And404And409() throws Exception {
        UUID analysisId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID commitId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();

        SkillAnalysisResultResponse response = new SkillAnalysisResultResponse(
            analysisId, userId, commitId, LocalDateTime.now(), 1, 1, 1, List.of()
        );
        when(skillAnalysisService.ingestAnalysisResult(any(SkillAnalysisResultRequest.class))).thenReturn(response);

        String validPayload = """
            {
              "analysisId": "%s",
              "userId": "%s",
              "commitId": "%s",
              "commitHash": "abc123def456",
              "analysisTimestamp": "2026-12-27T10:30:00",
              "detectedSkills": [
                {
                  "skillId": "%s",
                  "detectedLevel": "ADVANCED",
                  "confidenceScore": 0.88
                }
              ],
              "evidence": [
                {
                  "skillId": "%s",
                  "filePath": "src/main/java/App.java",
                  "evidenceType": "CLASS_IMPLEMENTATION",
                  "evidenceDescription": "Spring Boot class",
                  "confidenceScore": 0.88,
                  "verifiedAt": "2026-12-27T10:30:00"
                }
              ]
            }
            """.formatted(analysisId, userId, commitId, skillId, skillId);

        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.analysisId").value(analysisId.toString()))
            .andExpect(jsonPath("$.updatedSkillsCount").value(1))
            .andExpect(jsonPath("$.verifiedSkillsCount").value(1))
            .andExpect(jsonPath("$.evidenceRecordsCreated").value(1));

        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        String badScorePayload = validPayload.replace("0.88", "1.5");
        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(badScorePayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        when(skillAnalysisService.ingestAnalysisResult(any(SkillAnalysisResultRequest.class)))
            .thenThrow(new ResourceNotFoundException("Skill not found"));
        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validPayload))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        when(skillAnalysisService.ingestAnalysisResult(any(SkillAnalysisResultRequest.class)))
            .thenThrow(new ResourceConflictException("Already processed"));
        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validPayload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }
}
