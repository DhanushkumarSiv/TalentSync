package com.web.skillservice.controller;

import com.web.skillservice.dto.CreateRoleSkillRequest;
import com.web.skillservice.dto.RoleSkillResponse;
import com.web.skillservice.dto.UpdateRoleSkillRequest;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.exception.GlobalExceptionHandler;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.service.RoleSkillService;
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
class RoleSkillControllerTests {

    @Mock
    private RoleSkillService roleSkillService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new RoleSkillController(roleSkillService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private RoleSkillResponse sampleRoleSkill(UUID roleId, UUID skillId) {
        RoleSkillResponse response = new RoleSkillResponse();
        response.setRoleSkillId(UUID.randomUUID());
        response.setRoleId(roleId);
        response.setRoleName("Backend Engineer");
        response.setSkillId(skillId);
        response.setSkillName("Java");
        response.setRequiredLevel(ProficiencyLevel.ADVANCED);
        response.setMandatory(true);
        return response;
    }

    @Test
    void roleSkillCrudEndpointsAndErrorsWork() throws Exception {
        UUID roleId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        RoleSkillResponse rs = sampleRoleSkill(roleId, skillId);

        when(roleSkillService.addRoleSkill(eq(roleId), any(CreateRoleSkillRequest.class))).thenReturn(rs);
        when(roleSkillService.getRoleSkills(roleId)).thenReturn(List.of(rs));
        when(roleSkillService.updateRoleSkill(eq(roleId), eq(skillId), any(UpdateRoleSkillRequest.class))).thenReturn(rs);
        doNothing().when(roleSkillService).deleteRoleSkill(roleId, skillId);

        String body = """
            {
              "roleId": "%s",
              "skillId": "%s",
              "requiredLevel": "ADVANCED",
              "mandatory": true
            }
            """.formatted(roleId, skillId);

        mockMvc.perform(post("/api/v1/target-roles/{roleId}/skills", roleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/v1/target-roles/" + roleId + "/skills/" + skillId)))
            .andExpect(jsonPath("$.mandatory").value(true));

        mockMvc.perform(post("/api/v1/target-roles/{roleId}/skills", roleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/target-roles/{roleId}/skills", roleId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].skillName").value("Java"));

        mockMvc.perform(put("/api/v1/target-roles/{roleId}/skills/{skillId}", roleId, skillId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "mandatory": false }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/target-roles/{roleId}/skills/{skillId}", roleId, skillId))
            .andExpect(status().isNoContent());

        when(roleSkillService.addRoleSkill(eq(roleId), any(CreateRoleSkillRequest.class)))
            .thenThrow(new ResourceConflictException("Duplicate mapping"));
        mockMvc.perform(post("/api/v1/target-roles/{roleId}/skills", roleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        UUID missingSkill = UUID.randomUUID();
        doThrow(new ResourceNotFoundException("Not found"))
            .when(roleSkillService).deleteRoleSkill(roleId, missingSkill);
        mockMvc.perform(delete("/api/v1/target-roles/{roleId}/skills/{skillId}", roleId, missingSkill))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }
}
