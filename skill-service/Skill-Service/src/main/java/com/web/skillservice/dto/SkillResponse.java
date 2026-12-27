package com.web.skillservice.dto;

import com.web.skillservice.enums.SkillCategory;
import lombok.Data;

import java.util.UUID;

@Data
public class SkillResponse {

    private UUID skillId;
    private String skillName;
    private SkillCategory category;
    private String description;
}
