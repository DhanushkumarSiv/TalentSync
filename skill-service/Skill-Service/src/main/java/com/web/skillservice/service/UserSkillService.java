package com.web.skillservice.service;

import com.web.skillservice.dto.AddUserSkillRequest;
import com.web.skillservice.dto.UpdateUserSkillRequest;
import com.web.skillservice.dto.UserSkillResponse;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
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
 * Manages candidate self-declared skills.
 *
 * <p><strong>Temporary Phase 2 limitation:</strong> Authentication and authorization are
 * intentionally deferred. The {@code userId} argument is accepted directly from the API path
 * and must not be trusted as a verified production identity until API Gateway / JWT security
 * is integrated.
 */
@Service
@Validated
@RequiredArgsConstructor
public class UserSkillService {

    private final UserSkillRepository userSkillRepository;
    private final SkillRepository skillRepository;
    private final SkillServiceMapper mapper;

    @Transactional
    public UserSkillResponse addUserSkill(@NotNull UUID userId, @Valid @NotNull AddUserSkillRequest request) {
        if (!userId.equals(request.getUserId())) {
            throw new InvalidRequestException("Path userId does not match request body userId.");
        }

        Skill skill = skillRepository.findById(request.getSkillId())
            .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + request.getSkillId()));

        if (userSkillRepository.existsByUserIdAndSkillSkillId(userId, request.getSkillId())) {
            throw new ResourceConflictException(
                "User skill already exists for userId: " + userId + " and skillId: " + request.getSkillId()
            );
        }

        UserSkill userSkill = mapper.toEntity(request);
        userSkill.setUserId(userId);
        userSkill.setSkill(skill);
        userSkill.setDeclaredLevel(request.getDeclaredLevel());
        userSkill.setVerified(false);
        userSkill.setVerifiedLevel(null);
        userSkill.setConfidenceScore(null);

        UserSkill saved = userSkillRepository.save(userSkill);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<UserSkillResponse> getUserSkills(@NotNull UUID userId) {
        return userSkillRepository.findByUserId(userId).stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public UserSkillResponse getUserSkill(@NotNull UUID userId, @NotNull UUID skillId) {
        UserSkill userSkill = findUserSkillOrThrow(userId, skillId);
        return mapper.toResponse(userSkill);
    }

    @Transactional
    public UserSkillResponse updateDeclaredLevel(
        @NotNull UUID userId,
        @NotNull UUID skillId,
        @Valid @NotNull UpdateUserSkillRequest request
    ) {
        UserSkill existing = findUserSkillOrThrow(userId, skillId);
        mapper.updateEntityFromDto(request, existing);

        UserSkill updated = userSkillRepository.save(existing);
        return mapper.toResponse(updated);
    }

    @Transactional
    public void deleteUserSkill(@NotNull UUID userId, @NotNull UUID skillId) {
        UserSkill existing = findUserSkillOrThrow(userId, skillId);
        userSkillRepository.delete(existing);
    }

    private UserSkill findUserSkillOrThrow(UUID userId, UUID skillId) {
        return userSkillRepository.findByUserIdAndSkillSkillId(userId, skillId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "User skill not found for userId: " + userId + " and skillId: " + skillId
            ));
    }
}
