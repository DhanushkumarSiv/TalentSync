package com.web.skillservice.service;

import com.web.skillservice.dto.CodeEvidenceRequest;
import com.web.skillservice.dto.CodeEvidenceResponse;
import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

/**
 * Append-only persistence and retrieval service for AI-generated {@link CodeEvidence}.
 *
 * <p><strong>ER boundary note:</strong> Per the TalentSync ER diagram, {@code code_evidence}
 * references {@code commitId} (external Repository/GitHub UUID) and {@code skill_id}, with no
 * {@code user_id} column and no local {@code Commit} entity. Therefore
 * {@link #getEvidenceForUserSkill(UUID, UUID)} verifies the candidate's {@code UserSkill} exists
 * and returns historical evidence for that {@code skillId}; per-user commit ownership filtering
 * requires Repository/GitHub commit ownership lookup in a future integration step.
 */
@Service
@Validated
@RequiredArgsConstructor
public class CodeEvidenceService {

    private final CodeEvidenceRepository codeEvidenceRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final SkillServiceMapper mapper;

    /**
     * Persists a new historical evidence record without overwriting previous evidence.
     */
    @Transactional
    public CodeEvidenceResponse recordCodeEvidence(@Valid @NotNull CodeEvidenceRequest request) {
        ConfidenceScoreValidator.validate(request.getConfidenceScore());

        Skill skill = skillRepository.findById(request.getSkillId())
            .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + request.getSkillId()));

        CodeEvidence evidence = mapper.toEntity(request);
        evidence.setEvidenceId(null); // Always insert a new record; preserve historical evidence.
        evidence.setSkill(skill);

        CodeEvidence saved = codeEvidenceRepository.save(evidence);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CodeEvidenceResponse getEvidenceById(@NotNull UUID evidenceId) {
        CodeEvidence evidence = codeEvidenceRepository.findById(evidenceId)
            .orElseThrow(() -> new ResourceNotFoundException("Code evidence not found with id: " + evidenceId));
        return mapper.toResponse(evidence);
    }

    @Transactional(readOnly = true)
    public List<CodeEvidenceResponse> getEvidenceForUserSkill(@NotNull UUID userId, @NotNull UUID skillId) {
        if (!userSkillRepository.existsByUserIdAndSkillSkillId(userId, skillId)) {
            throw new ResourceNotFoundException(
                "User skill not found for userId: " + userId + " and skillId: " + skillId
            );
        }
        return codeEvidenceRepository.findBySkillSkillIdOrderByVerifiedAtDesc(skillId).stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<CodeEvidenceResponse> getEvidenceByCommitId(@NotNull UUID commitId) {
        return codeEvidenceRepository.findByCommitIdOrderByVerifiedAtDesc(commitId).stream()
            .map(mapper::toResponse)
            .toList();
    }
}
