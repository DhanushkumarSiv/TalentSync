package com.web.skillservice.service;

import com.web.skillservice.dto.CreateRoleSkillRequest;
import com.web.skillservice.dto.RoleSkillResponse;
import com.web.skillservice.dto.UpdateRoleSkillRequest;
import com.web.skillservice.entity.RoleSkill;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.repository.RoleSkillRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.TargetRoleRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class RoleSkillService {

    private final RoleSkillRepository roleSkillRepository;
    private final TargetRoleRepository targetRoleRepository;
    private final SkillRepository skillRepository;
    private final SkillServiceMapper mapper;

    @Transactional
    public RoleSkillResponse addRoleSkill(@NotNull UUID roleId, @Valid @NotNull CreateRoleSkillRequest request) {
        if (!roleId.equals(request.getRoleId())) {
            throw new InvalidRequestException("Path roleId does not match request body roleId.");
        }

        TargetRole targetRole = targetRoleRepository.findById(roleId)
            .orElseThrow(() -> new ResourceNotFoundException("Target role not found with id: " + roleId));

        Skill skill = skillRepository.findById(request.getSkillId())
            .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + request.getSkillId()));

        if (roleSkillRepository.existsByTargetRoleRoleIdAndSkillSkillId(roleId, request.getSkillId())) {
            throw new ResourceConflictException(
                "Role skill mapping already exists for roleId: " + roleId + " and skillId: " + request.getSkillId()
            );
        }

        RoleSkill roleSkill = mapper.toEntity(request);
        roleSkill.setTargetRole(targetRole);
        roleSkill.setSkill(skill);

        RoleSkill saved = roleSkillRepository.save(roleSkill);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RoleSkillResponse> getRoleSkills(@NotNull UUID roleId) {
        if (!targetRoleRepository.existsById(roleId)) {
            throw new ResourceNotFoundException("Target role not found with id: " + roleId);
        }
        return roleSkillRepository.findByTargetRoleRoleId(roleId).stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional
    public RoleSkillResponse updateRoleSkill(
        @NotNull UUID roleId,
        @NotNull UUID skillId,
        @Valid @NotNull UpdateRoleSkillRequest request
    ) {
        RoleSkill existing = findRoleSkillOrThrow(roleId, skillId);
        mapper.updateEntityFromDto(request, existing);

        RoleSkill updated = roleSkillRepository.save(existing);
        return mapper.toResponse(updated);
    }

    @Transactional
    public void deleteRoleSkill(@NotNull UUID roleId, @NotNull UUID skillId) {
        RoleSkill existing = findRoleSkillOrThrow(roleId, skillId);
        roleSkillRepository.delete(existing);
    }

    private RoleSkill findRoleSkillOrThrow(UUID roleId, UUID skillId) {
        return roleSkillRepository.findByTargetRoleRoleIdAndSkillSkillId(roleId, skillId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Role skill mapping not found for roleId: " + roleId + " and skillId: " + skillId
            ));
    }
}
