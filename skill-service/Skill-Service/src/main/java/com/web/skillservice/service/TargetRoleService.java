package com.web.skillservice.service;

import com.web.skillservice.dto.CreateTargetRoleRequest;
import com.web.skillservice.dto.TargetRoleResponse;
import com.web.skillservice.dto.UpdateTargetRoleRequest;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.repository.RoleSkillRepository;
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
public class TargetRoleService {

    private final TargetRoleRepository targetRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final SkillServiceMapper mapper;

    @Transactional
    public TargetRoleResponse createTargetRole(@Valid @NotNull CreateTargetRoleRequest request) {
        String trimmedName = request.getRoleName().trim();
        if (targetRoleRepository.existsByRoleNameIgnoreCase(trimmedName)) {
            throw new ResourceConflictException("Target role already exists with name: " + trimmedName);
        }

        TargetRole role = mapper.toEntity(request);
        role.setRoleName(trimmedName);

        TargetRole saved = targetRoleRepository.save(role);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TargetRoleResponse> getAllTargetRoles() {
        return targetRoleRepository.findAll().stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public TargetRoleResponse getTargetRoleById(@NotNull UUID roleId) {
        return mapper.toResponse(findTargetRoleOrThrow(roleId));
    }

    @Transactional
    public TargetRoleResponse updateTargetRole(@NotNull UUID roleId, @Valid @NotNull UpdateTargetRoleRequest request) {
        TargetRole existing = findTargetRoleOrThrow(roleId);

        if (request.getRoleName() != null) {
            String trimmedName = request.getRoleName().trim();
            if (!trimmedName.equalsIgnoreCase(existing.getRoleName())
                && targetRoleRepository.existsByRoleNameIgnoreCase(trimmedName)) {
                throw new ResourceConflictException("Target role already exists with name: " + trimmedName);
            }
            request.setRoleName(trimmedName);
        }

        mapper.updateEntityFromDto(request, existing);
        TargetRole updated = targetRoleRepository.save(existing);
        return mapper.toResponse(updated);
    }

    @Transactional
    public void deleteTargetRole(@NotNull UUID roleId) {
        if (!targetRoleRepository.existsById(roleId)) {
            throw new ResourceNotFoundException("Target role not found with id: " + roleId);
        }
        if (roleSkillRepository.existsByTargetRoleRoleId(roleId)) {
            throw new ResourceConflictException(
                "Cannot delete target role with id: " + roleId + " because RoleSkill mappings still reference it."
            );
        }
        targetRoleRepository.deleteById(roleId);
    }

    private TargetRole findTargetRoleOrThrow(UUID roleId) {
        return targetRoleRepository.findById(roleId)
            .orElseThrow(() -> new ResourceNotFoundException("Target role not found with id: " + roleId));
    }
}
