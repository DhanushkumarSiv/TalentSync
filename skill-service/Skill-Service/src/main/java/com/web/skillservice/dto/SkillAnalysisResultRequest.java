package com.web.skillservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class SkillAnalysisResultRequest {

    @NotNull(message = "Analysis ID is required")
    private UUID analysisId;

    @NotNull(message = "User ID is required")
    private UUID userId;

    private UUID repositoryId;

    @NotNull(message = "Commit ID is required")
    private UUID commitId;

    @NotBlank(message = "Commit hash is required")
    @Size(max = 64, message = "Commit hash must not exceed 64 characters")
    private String commitHash;

    @NotNull(message = "Analysis timestamp is required")
    private LocalDateTime analysisTimestamp;

    @NotNull(message = "Detected skills list is required")
    private List<@Valid DetectedSkillDto> detectedSkills;

    @NotNull(message = "Evidence list is required")
    private List<@Valid AnalysisEvidenceDto> evidence;
}
