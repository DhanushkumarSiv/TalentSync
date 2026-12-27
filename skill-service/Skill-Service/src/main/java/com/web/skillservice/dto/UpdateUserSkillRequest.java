package com.web.skillservice.dto;

import com.web.skillservice.enums.ProficiencyLevel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserSkillRequest {

    @NotNull(message = "Declared proficiency level is required")
    private ProficiencyLevel declaredLevel;
}
