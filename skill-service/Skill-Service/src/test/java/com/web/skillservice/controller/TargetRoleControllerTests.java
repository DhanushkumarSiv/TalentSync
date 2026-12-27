package com.web.skillservice.controller;

import com.web.skillservice.dto.CreateTargetRoleRequest;
import com.web.skillservice.dto.TargetRoleResponse;
import com.web.skillservice.dto.UpdateTargetRoleRequest;
import com.web.skillservice.exception.GlobalExceptionHandler;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.service.TargetRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TargetRoleControllerTests {

    @Mock
    private TargetRoleService targetRoleService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TargetRoleController(targetRoleService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private TargetRoleResponse sampleRole(UUID roleId) {
        TargetRoleResponse response = new TargetRoleResponse();
        response.setRoleId(roleId);
        response.setRoleName("Backend Engineer");
        response.setDescription("Build APIs");
        return response;
    }

    @Test
    void targetRoleCrudEndpointsAndErrorsWork() throws Exception {
        UUID roleId = UUID.randomUUID();
        TargetRoleResponse role = sampleRole(roleId);

        when(targetRoleService.createTargetRole(any(CreateTargetRoleRequest.class))).thenReturn(role);
        when(targetRoleService.getAllTargetRoles()).thenReturn(List.of(role));
        when(targetRoleService.getTargetRoleById(roleId)).thenReturn(role);
        when(targetRoleService.updateTargetRole(eq(roleId), any(UpdateTargetRoleRequest.class))).thenReturn(role);
        doNothing().when(targetRoleService).deleteTargetRole(roleId);

        mockMvc.perform(post("/api/v1/target-roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "roleName": "Backend Engineer", "description": "Build APIs" }
                    """))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/v1/target-roles/" + roleId)))
            .andExpect(jsonPath("$.roleId").value(roleId.toString()));

        mockMvc.perform(post("/api/v1/target-roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/target-roles"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].roleName").value("Backend Engineer"));

        mockMvc.perform(get("/api/v1/target-roles/{roleId}", roleId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.roleId").value(roleId.toString()));

        mockMvc.perform(put("/api/v1/target-roles/{roleId}", roleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "description": "Updated" }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/target-roles/{roleId}", roleId))
            .andExpect(status().isNoContent());

        UUID referencedId = UUID.randomUUID();
        doThrow(new ResourceConflictException("Referenced by RoleSkill"))
            .when(targetRoleService).deleteTargetRole(referencedId);
        mockMvc.perform(delete("/api/v1/target-roles/{roleId}", referencedId))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        UUID missingId = UUID.randomUUID();
        when(targetRoleService.getTargetRoleById(missingId))
            .thenThrow(new ResourceNotFoundException("Not found"));
        mockMvc.perform(get("/api/v1/target-roles/{roleId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }
}
