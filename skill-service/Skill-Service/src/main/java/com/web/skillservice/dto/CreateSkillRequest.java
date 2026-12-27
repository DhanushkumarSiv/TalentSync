package com.web.skillservice.dto;

import com.web.skillservice.enums.SkillCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateSkillRequest {

    @NotBlank(message = "Skill name is required")
    @Size(max = 100, message = "Skill name must not exceed 100 characters")
    private String skillName;

    @NotNull(message = "Skill category is required")
    private SkillCategory category;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;
}
