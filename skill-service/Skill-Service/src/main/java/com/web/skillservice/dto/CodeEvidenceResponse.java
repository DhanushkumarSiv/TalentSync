package com.web.skillservice.dto;

import com.web.skillservice.enums.EvidenceType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class CodeEvidenceResponse {

    private UUID evidenceId;
    private UUID commitId;
    private UUID skillId;
    private String skillName;
    private String filePath;
    private EvidenceType evidenceType;
    private String evidenceDescription;
    private Float confidenceScore;
    private LocalDateTime verifiedAt;
}
