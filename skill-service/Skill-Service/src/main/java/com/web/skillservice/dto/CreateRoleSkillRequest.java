package com.web.skillservice.dto;

import com.web.skillservice.enums.ProficiencyLevel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateRoleSkillRequest {

    @NotNull(message = "Role ID is required")
    private UUID roleId;

    @NotNull(message = "Skill ID is required")
    private UUID skillId;

    @NotNull(message = "Required proficiency level is required")
    private ProficiencyLevel requiredLevel;

    @NotNull(message = "Mandatory flag is required")
    private Boolean mandatory;
}
