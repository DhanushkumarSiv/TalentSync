package com.web.skillservice.controller;

import com.web.skillservice.dto.AddUserSkillRequest;
import com.web.skillservice.dto.UpdateUserSkillRequest;
import com.web.skillservice.dto.UserSkillResponse;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.GlobalExceptionHandler;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.service.UserSkillService;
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
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserSkillControllerTests {

    @Mock
    private UserSkillService userSkillService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserSkillController(userSkillService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private UserSkillResponse unverifiedResponse(UUID userId, UUID skillId, ProficiencyLevel level) {
        UserSkillResponse response = new UserSkillResponse();
        response.setUserSkillId(UUID.randomUUID());
        response.setUserId(userId);
        response.setSkillId(skillId);
        response.setSkillName("Java");
        response.setCategory(SkillCategory.PROGRAMMING_LANGUAGE);
        response.setDeclaredLevel(level);
        response.setVerified(false);
        response.setVerifiedLevel(null);
        response.setConfidenceScore(null);
        return response;
    }

    @Test
    void addUserSkillReturns201AndIgnoresInjectedVerificationFields() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        when(userSkillService.addUserSkill(eq(userId), any(AddUserSkillRequest.class)))
            .thenReturn(unverifiedResponse(userId, skillId, ProficiencyLevel.INTERMEDIATE));

        String payload = """
            {
              "userId": "%s",
              "skillId": "%s",
              "declaredLevel": "INTERMEDIATE",
              "verified": true,
              "verifiedLevel": "EXPERT",
              "confidenceScore": 1.0
            }
            """.formatted(userId, skillId);

        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/v1/users/" + userId + "/skills/" + skillId)))
            .andExpect(jsonPath("$.verified").value(false))
            .andExpect(jsonPath("$.verifiedLevel").value(nullValue()))
            .andExpect(jsonPath("$.confidenceScore").value(nullValue()));
    }

    @Test
    void addUserSkillReturns400OnInvalidOrMismatchedAnd404And409() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        when(userSkillService.addUserSkill(eq(userId), any(AddUserSkillRequest.class)))
            .thenThrow(new InvalidRequestException("Path userId does not match request body userId."));

        String validBody = """
            { "userId": "%s", "skillId": "%s", "declaredLevel": "BEGINNER" }
            """.formatted(UUID.randomUUID(), skillId);

        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validBody))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        when(userSkillService.addUserSkill(eq(userId), any(AddUserSkillRequest.class)))
            .thenThrow(new ResourceNotFoundException("Skill not found"));
        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validBody))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        when(userSkillService.addUserSkill(eq(userId), any(AddUserSkillRequest.class)))
            .thenThrow(new ResourceConflictException("User skill already exists"));
        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validBody))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getListGetSingleUpdateAndDeleteWork() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        UserSkillResponse resp = unverifiedResponse(userId, skillId, ProficiencyLevel.ADVANCED);

        when(userSkillService.getUserSkills(userId)).thenReturn(List.of(resp));
        when(userSkillService.getUserSkill(userId, skillId)).thenReturn(resp);
        when(userSkillService.updateDeclaredLevel(eq(userId), eq(skillId), any(UpdateUserSkillRequest.class)))
            .thenReturn(resp);
        doNothing().when(userSkillService).deleteUserSkill(userId, skillId);

        mockMvc.perform(get("/api/v1/users/{userId}/skills", userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].skillId").value(skillId.toString()));

        mockMvc.perform(get("/api/v1/users/{userId}/skills/{skillId}", userId, skillId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.declaredLevel").value("ADVANCED"));

        mockMvc.perform(put("/api/v1/users/{userId}/skills/{skillId}", userId, skillId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "declaredLevel": "ADVANCED", "verified": true, "confidenceScore": 0.99 }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verified").value(false))
            .andExpect(jsonPath("$.confidenceScore").value(nullValue()));

        mockMvc.perform(put("/api/v1/users/{userId}/skills/{skillId}", userId, skillId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(delete("/api/v1/users/{userId}/skills/{skillId}", userId, skillId))
            .andExpect(status().isNoContent());
        verify(userSkillService).deleteUserSkill(userId, skillId);

        UUID missingSkill = UUID.randomUUID();
        doThrow(new ResourceNotFoundException("Not found"))
            .when(userSkillService).deleteUserSkill(userId, missingSkill);
        mockMvc.perform(delete("/api/v1/users/{userId}/skills/{skillId}", userId, missingSkill))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/users/not-a-uuid/skills"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }
}
