package com.web.skillservice.dto;

import com.web.skillservice.enums.EvidenceType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class CodeEvidenceRequest {

    @NotNull(message = "Commit ID is required")
    private UUID commitId;

    @NotNull(message = "Skill ID is required")
    private UUID skillId;

    @NotBlank(message = "File path is required")
    @Size(max = 500, message = "File path must not exceed 500 characters")
    private String filePath;

    @NotNull(message = "Evidence type is required")
    private EvidenceType evidenceType;

    @Size(max = 5000, message = "Evidence description must not exceed 5000 characters")
    private String evidenceDescription;

    @NotNull(message = "Confidence score is required")
    @DecimalMin(value = "0.0", message = "Confidence score must be between 0.0 and 1.0")
    @DecimalMax(value = "1.0", message = "Confidence score must be between 0.0 and 1.0")
    private Float confidenceScore;

    @NotNull(message = "Verified timestamp is required")
    private LocalDateTime verifiedAt;
}
