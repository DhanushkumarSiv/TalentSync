package com.web.skillservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateTargetRoleRequest {

    @NotBlank(message = "Role name is required")
    @Size(min = 2, max = 150, message = "Role name must be between 2 and 150 characters")
    private String roleName;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;
}
