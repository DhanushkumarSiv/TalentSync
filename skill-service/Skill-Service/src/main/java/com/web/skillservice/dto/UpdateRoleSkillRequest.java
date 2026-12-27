package com.web.skillservice.dto;

import com.web.skillservice.enums.ProficiencyLevel;
import lombok.Data;

@Data
public class UpdateRoleSkillRequest {

    private ProficiencyLevel requiredLevel;
    private Boolean mandatory;
}
