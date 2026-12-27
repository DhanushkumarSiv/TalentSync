package com.web.skillservice.service;

import com.web.skillservice.dto.CreateSkillRequest;
import com.web.skillservice.dto.SkillResponse;
import com.web.skillservice.dto.UpdateSkillRequest;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.RoleSkillRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class SkillService {

    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final CodeEvidenceRepository codeEvidenceRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final SkillServiceMapper mapper;

    @Transactional
    public SkillResponse createSkill(@Valid @NotNull CreateSkillRequest request) {
        String trimmedName = request.getSkillName().trim();
        if (skillRepository.existsBySkillNameIgnoreCase(trimmedName)) {
            throw new ResourceConflictException("Skill already exists with name: " + trimmedName);
        }

        Skill skill = mapper.toEntity(request);
        skill.setSkillName(trimmedName);

        Skill saved = skillRepository.save(skill);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> getAllSkills() {
        return skillRepository.findAll().stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public SkillResponse getSkillById(@NotNull UUID skillId) {
        Skill skill = findSkillOrThrow(skillId);
        return mapper.toResponse(skill);
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> searchSkillsByName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidRequestException("Search query 'name' must not be blank.");
        }
        return skillRepository.findBySkillNameContainingIgnoreCase(name.trim()).stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> getSkillsByCategory(@NotNull SkillCategory category) {
        return skillRepository.findByCategory(category).stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional
    public SkillResponse updateSkill(@NotNull UUID skillId, @Valid @NotNull UpdateSkillRequest request) {
        Skill existing = findSkillOrThrow(skillId);

        if (request.getSkillName() != null) {
            String trimmedName = request.getSkillName().trim();
            if (!trimmedName.equalsIgnoreCase(existing.getSkillName())
                && skillRepository.existsBySkillNameIgnoreCase(trimmedName)) {
                throw new ResourceConflictException("Skill already exists with name: " + trimmedName);
            }
            request.setSkillName(trimmedName);
        }

        mapper.updateEntityFromDto(request, existing);
        Skill updated = skillRepository.save(existing);
        return mapper.toResponse(updated);
    }

    @Transactional
    public void deleteSkill(@NotNull UUID skillId) {
        if (!skillRepository.existsById(skillId)) {
            throw new ResourceNotFoundException("Skill not found with id: " + skillId);
        }

        List<String> references = new ArrayList<>();
        if (userSkillRepository.existsBySkillSkillId(skillId)) {
            references.add("UserSkill");
        }
        if (codeEvidenceRepository.existsBySkillSkillId(skillId)) {
            references.add("CodeEvidence");
        }
        if (roleSkillRepository.existsBySkillSkillId(skillId)) {
            references.add("RoleSkill");
        }

        if (!references.isEmpty()) {
            throw new ResourceConflictException(
                "Cannot delete skill with id: " + skillId
                    + " because it is still referenced by: " + String.join(", ", references) + "."
            );
        }

        skillRepository.deleteById(skillId);
    }

    private Skill findSkillOrThrow(UUID skillId) {
        return skillRepository.findById(skillId)
            .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + skillId));
    }
}
