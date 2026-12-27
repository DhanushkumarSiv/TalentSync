package com.web.skillservice.dto;

import com.web.skillservice.enums.ProficiencyLevel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class AddUserSkillRequest {

    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotNull(message = "Skill ID is required")
    private UUID skillId;

    @NotNull(message = "Declared proficiency level is required")
    private ProficiencyLevel declaredLevel;
}
