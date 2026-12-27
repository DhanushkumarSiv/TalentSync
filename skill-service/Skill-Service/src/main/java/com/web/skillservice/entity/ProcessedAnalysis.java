package com.web.skillservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "processed_analyses",
    indexes = {
        @Index(name = "idx_processed_analyses_user_id", columnList = "user_id"),
        @Index(name = "idx_processed_analyses_commit_id", columnList = "commit_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcessedAnalysis {

    @Id
    @Column(name = "analysis_id", nullable = false, updatable = false)
    private UUID analysisId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "repository_id")
    private UUID repositoryId;

    @Column(name = "commit_id", nullable = false)
    private UUID commitId;

    @Column(name = "commit_hash", nullable = false, length = 64)
    private String commitHash;

    @Column(name = "analysis_timestamp", nullable = false)
    private LocalDateTime analysisTimestamp;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt;

    @Column(name = "detected_skill_count", nullable = false)
    private int detectedSkillCount;

    @Column(name = "evidence_count", nullable = false)
    private int evidenceCount;
}
