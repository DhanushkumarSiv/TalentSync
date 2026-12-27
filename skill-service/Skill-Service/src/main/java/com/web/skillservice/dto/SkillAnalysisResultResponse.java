package com.web.skillservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
public class SkillAnalysisResultResponse {

    private UUID analysisId;
    private UUID userId;
    private UUID commitId;
    private LocalDateTime processedAt;
    private int updatedSkillsCount;
    private int verifiedSkillsCount;
    private int evidenceRecordsCreated;
    private List<UserSkillResponse> updatedSkills;
}
