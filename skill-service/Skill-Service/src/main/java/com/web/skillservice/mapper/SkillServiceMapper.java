package com.web.skillservice.mapper;

import com.web.skillservice.dto.AddUserSkillRequest;
import com.web.skillservice.dto.CodeEvidenceRequest;
import com.web.skillservice.dto.CodeEvidenceResponse;
import com.web.skillservice.dto.CreateRoleSkillRequest;
import com.web.skillservice.dto.CreateSkillRequest;
import com.web.skillservice.dto.CreateTargetRoleRequest;
import com.web.skillservice.dto.RoleSkillResponse;
import com.web.skillservice.dto.SkillResponse;
import com.web.skillservice.dto.TargetRoleResponse;
import com.web.skillservice.dto.UpdateRoleSkillRequest;
import com.web.skillservice.dto.UpdateSkillRequest;
import com.web.skillservice.dto.UpdateTargetRoleRequest;
import com.web.skillservice.dto.UpdateUserSkillRequest;
import com.web.skillservice.dto.UserSkillResponse;
import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.RoleSkill;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.entity.UserSkill;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SkillServiceMapper {

    // Skill
    SkillResponse toResponse(Skill skill);

    @Mapping(target = "skillId", ignore = true)
    Skill toEntity(CreateSkillRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "skillId", ignore = true)
    void updateEntityFromDto(UpdateSkillRequest request, @MappingTarget Skill skill);

    // UserSkill
    @Mapping(target = "skillId", source = "skill.skillId")
    @Mapping(target = "skillName", source = "skill.skillName")
    @Mapping(target = "category", source = "skill.category")
    UserSkillResponse toResponse(UserSkill userSkill);

    @Mapping(target = "userSkillId", ignore = true)
    @Mapping(target = "skill", ignore = true)
    @Mapping(target = "verifiedLevel", ignore = true)
    @Mapping(target = "verified", constant = "false")
    @Mapping(target = "confidenceScore", ignore = true)
    UserSkill toEntity(AddUserSkillRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "userSkillId", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "skill", ignore = true)
    @Mapping(target = "verifiedLevel", ignore = true)
    @Mapping(target = "verified", ignore = true)
    @Mapping(target = "confidenceScore", ignore = true)
    void updateEntityFromDto(UpdateUserSkillRequest request, @MappingTarget UserSkill userSkill);

    // CodeEvidence
    @Mapping(target = "skillId", source = "skill.skillId")
    @Mapping(target = "skillName", source = "skill.skillName")
    CodeEvidenceResponse toResponse(CodeEvidence codeEvidence);

    @Mapping(target = "evidenceId", ignore = true)
    @Mapping(target = "skill", ignore = true)
    CodeEvidence toEntity(CodeEvidenceRequest request);

    // TargetRole
    TargetRoleResponse toResponse(TargetRole targetRole);

    @Mapping(target = "roleId", ignore = true)
    TargetRole toEntity(CreateTargetRoleRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "roleId", ignore = true)
    void updateEntityFromDto(UpdateTargetRoleRequest request, @MappingTarget TargetRole targetRole);

    // RoleSkill
    @Mapping(target = "roleId", source = "targetRole.roleId")
    @Mapping(target = "roleName", source = "targetRole.roleName")
    @Mapping(target = "skillId", source = "skill.skillId")
    @Mapping(target = "skillName", source = "skill.skillName")
    RoleSkillResponse toResponse(RoleSkill roleSkill);

    @Mapping(target = "roleSkillId", ignore = true)
    @Mapping(target = "targetRole", ignore = true)
    @Mapping(target = "skill", ignore = true)
    RoleSkill toEntity(CreateRoleSkillRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "roleSkillId", ignore = true)
    @Mapping(target = "targetRole", ignore = true)
    @Mapping(target = "skill", ignore = true)
    void updateEntityFromDto(UpdateRoleSkillRequest request, @MappingTarget RoleSkill roleSkill);
}
