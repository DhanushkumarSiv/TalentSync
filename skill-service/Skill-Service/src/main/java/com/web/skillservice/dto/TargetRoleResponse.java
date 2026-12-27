package com.web.skillservice.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class TargetRoleResponse {

    private UUID roleId;
    private String roleName;
    private String description;
}
