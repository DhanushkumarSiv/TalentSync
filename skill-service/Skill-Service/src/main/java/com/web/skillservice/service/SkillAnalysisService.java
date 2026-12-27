package com.web.skillservice.service;

import com.web.skillservice.dto.AnalysisEvidenceDto;
import com.web.skillservice.dto.DetectedSkillDto;
import com.web.skillservice.dto.SkillAnalysisResultRequest;
import com.web.skillservice.dto.SkillAnalysisResultResponse;
import com.web.skillservice.dto.UserSkillResponse;
import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.ProcessedAnalysis;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.ProcessedAnalysisRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Trusted internal workflow for ingesting AI skill-analysis results.
 *
 * <p><strong>Security note:</strong> Service-to-service authentication is deferred in Phase 2.
 * Do not expose the controller endpoint publicly until authentication/authorization is enforced.
 */
@Service
@Validated
@RequiredArgsConstructor
public class SkillAnalysisService {

    private final ProcessedAnalysisRepository processedAnalysisRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final CodeEvidenceRepository codeEvidenceRepository;
    private final SkillServiceMapper mapper;

    @Value("${skill.verification.min-confidence-score:0.6}")
    private float minConfidenceScore = 0.6f;

    @Transactional
    public SkillAnalysisResultResponse ingestAnalysisResult(@Valid @NotNull SkillAnalysisResultRequest request) {
        ConfidenceScoreValidator.validate(minConfidenceScore);

        if (processedAnalysisRepository.existsById(request.getAnalysisId())) {
            throw new ResourceConflictException(
                "Analysis result has already been processed for analysisId: " + request.getAnalysisId()
            );
        }

        // Phase 1: Validate all confidence scores and resolve all skills before mutating state.
        List<ResolvedDetectedSkill> resolvedSkills = new ArrayList<>();
        for (DetectedSkillDto dto : request.getDetectedSkills()) {
            ConfidenceScoreValidator.validate(dto.getConfidenceScore());
            Skill skill = resolveSkill(dto.getSkillId(), dto.getSkillName());
            resolvedSkills.add(new ResolvedDetectedSkill(skill, dto));
        }

        List<ResolvedEvidence> resolvedEvidence = new ArrayList<>();
        for (AnalysisEvidenceDto dto : request.getEvidence()) {
            ConfidenceScoreValidator.validate(dto.getConfidenceScore());
            Skill skill = resolveSkill(dto.getSkillId(), dto.getSkillName());
            resolvedEvidence.add(new ResolvedEvidence(skill, dto));
        }

        // Phase 2: Find or create UserSkill rows, preserving declaredLevel and applying verification policy.
        List<UserSkillResponse> updatedSkillResponses = new ArrayList<>();
        int verifiedCount = 0;

        for (ResolvedDetectedSkill item : resolvedSkills) {
            Skill skill = item.skill();
            DetectedSkillDto dto = item.dto();

            UserSkill userSkill = userSkillRepository
                .findByUserIdAndSkillSkillId(request.getUserId(), skill.getSkillId())
                .orElseGet(() -> UserSkill.builder()
                    .userId(request.getUserId())
                    .skill(skill)
                    .declaredLevel(null) // Never fabricate a candidate self-declaration.
                    .verified(false)
                    .build());

            userSkill.setVerifiedLevel(dto.getDetectedLevel());
            userSkill.setConfidenceScore(dto.getConfidenceScore());
            if (dto.getConfidenceScore() >= minConfidenceScore) {
                userSkill.setVerified(true);
            }

            UserSkill saved = userSkillRepository.save(userSkill);
            if (saved.isVerified()) {
                verifiedCount++;
            }
            updatedSkillResponses.add(mapper.toResponse(saved));
        }

        // Phase 3: Append new CodeEvidence records (never overwrite or delete history).
        for (ResolvedEvidence item : resolvedEvidence) {
            AnalysisEvidenceDto dto = item.dto();
            CodeEvidence evidence = CodeEvidence.builder()
                .commitId(request.getCommitId())
                .skill(item.skill())
                .filePath(dto.getFilePath())
                .evidenceType(dto.getEvidenceType())
                .evidenceDescription(dto.getEvidenceDescription())
                .confidenceScore(dto.getConfidenceScore())
                .verifiedAt(dto.getVerifiedAt())
                .build();
            codeEvidenceRepository.save(evidence);
        }

        // Phase 4: Record durable idempotency marker atomically within the same transaction.
        LocalDateTime processedAt = LocalDateTime.now();
        ProcessedAnalysis processedAnalysis = ProcessedAnalysis.builder()
            .analysisId(request.getAnalysisId())
            .userId(request.getUserId())
            .repositoryId(request.getRepositoryId())
            .commitId(request.getCommitId())
            .commitHash(request.getCommitHash().trim())
            .analysisTimestamp(request.getAnalysisTimestamp())
            .processedAt(processedAt)
            .detectedSkillCount(resolvedSkills.size())
            .evidenceCount(resolvedEvidence.size())
            .build();
        processedAnalysisRepository.saveAndFlush(processedAnalysis);

        return new SkillAnalysisResultResponse(
            request.getAnalysisId(),
            request.getUserId(),
            request.getCommitId(),
            processedAt,
            updatedSkillResponses.size(),
            verifiedCount,
            resolvedEvidence.size(),
            updatedSkillResponses
        );
    }

    private Skill resolveSkill(UUID skillId, String skillName) {
        boolean hasId = skillId != null;
        boolean hasName = skillName != null && !skillName.isBlank();

        if (!hasId && !hasName) {
            throw new InvalidRequestException("Each skill reference must provide either skillId or skillName.");
        }

        if (hasId) {
            Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + skillId));
            if (hasName && !skill.getSkillName().equalsIgnoreCase(skillName.trim())) {
                throw new InvalidRequestException(
                    "Provided skillName '" + skillName.trim() + "' does not match skillId " + skillId + "."
                );
            }
            return skill;
        }

        String trimmed = skillName.trim();
        return skillRepository.findBySkillNameIgnoreCase(trimmed)
            .orElseThrow(() -> new ResourceNotFoundException("Skill not found with name: " + trimmed));
    }

    private record ResolvedDetectedSkill(Skill skill, DetectedSkillDto dto) {}

    private record ResolvedEvidence(Skill skill, AnalysisEvidenceDto dto) {}
}
