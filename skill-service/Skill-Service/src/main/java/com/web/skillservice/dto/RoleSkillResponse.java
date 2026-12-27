package com.web.skillservice.dto;

import com.web.skillservice.enums.ProficiencyLevel;
import lombok.Data;

import java.util.UUID;

@Data
public class RoleSkillResponse {

    private UUID roleSkillId;
    private UUID roleId;
    private String roleName;
    private UUID skillId;
    private String skillName;
    private ProficiencyLevel requiredLevel;
    private boolean mandatory;
}
