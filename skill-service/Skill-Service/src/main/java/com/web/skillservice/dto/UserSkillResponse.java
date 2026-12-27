package com.web.skillservice.dto;

import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import lombok.Data;

import java.util.UUID;

@Data
public class UserSkillResponse {

    private UUID userSkillId;
    private UUID userId;
    private UUID skillId;
    private String skillName;
    private SkillCategory category;
    private ProficiencyLevel declaredLevel;
    private ProficiencyLevel verifiedLevel;
    private boolean verified;
    private Float confidenceScore;
}
