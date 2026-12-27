package com.web.skillservice.dto;

import com.web.skillservice.enums.SkillCategory;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateSkillRequest {

    @Size(min = 1, max = 100, message = "Skill name must be between 1 and 100 characters")
    @Pattern(regexp = ".*\\S.*", message = "Skill name must not be blank")
    private String skillName;

    private SkillCategory category;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;
}
