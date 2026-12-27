package com.web.skillservice.controller;

import com.web.skillservice.dto.CreateSkillRequest;
import com.web.skillservice.dto.SkillResponse;
import com.web.skillservice.dto.UpdateSkillRequest;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.GlobalExceptionHandler;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.service.SkillService;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.notNullValue;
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
class SkillControllerTests {

    @Mock
    private SkillService skillService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SkillController(skillService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private SkillResponse sampleSkill(UUID skillId) {
        SkillResponse response = new SkillResponse();
        response.setSkillId(skillId);
        response.setSkillName("Java");
        response.setCategory(SkillCategory.PROGRAMMING_LANGUAGE);
        response.setDescription("Core Java");
        return response;
    }

    @Test
    void createSkillReturns201AndHandlesValidationAndConflict() throws Exception {
        UUID skillId = UUID.randomUUID();
        when(skillService.createSkill(any(CreateSkillRequest.class))).thenReturn(sampleSkill(skillId));

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "skillName": "Java",
                      "category": "PROGRAMMING_LANGUAGE",
                      "description": "Core Java"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/v1/skills/" + skillId)))
            .andExpect(jsonPath("$.skillId").value(skillId.toString()))
            .andExpect(jsonPath("$.skillName").value("Java"));

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.message").value(containsString("skillName")))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/api/v1/skills"));

        when(skillService.createSkill(any(CreateSkillRequest.class)))
            .thenThrow(new ResourceConflictException("Skill already exists with name: Java"));

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "skillName": "Java",
                      "category": "PROGRAMMING_LANGUAGE"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getAllSearchCategoryAndGetByIdWork() throws Exception {
        UUID skillId = UUID.randomUUID();
        SkillResponse skill = sampleSkill(skillId);

        when(skillService.getAllSkills()).thenReturn(List.of(skill));
        when(skillService.searchSkillsByName("java")).thenReturn(List.of(skill));
        when(skillService.getSkillsByCategory(SkillCategory.PROGRAMMING_LANGUAGE)).thenReturn(List.of(skill));
        when(skillService.getSkillById(skillId)).thenReturn(skill);

        mockMvc.perform(get("/api/v1/skills"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].skillName").value("Java"));

        mockMvc.perform(get("/api/v1/skills/search").param("name", "java"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].skillId").value(skillId.toString()));

        mockMvc.perform(get("/api/v1/skills/category/PROGRAMMING_LANGUAGE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].category").value("PROGRAMMING_LANGUAGE"));

        mockMvc.perform(get("/api/v1/skills/{skillId}", skillId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.skillId").value(skillId.toString()));
    }

    @Test
    void invalidSearchCategoryAndMissingIdReturnProperErrorResponses() throws Exception {
        when(skillService.searchSkillsByName("  "))
            .thenThrow(new InvalidRequestException("Search query 'name' must not be blank."));
        mockMvc.perform(get("/api/v1/skills/search").param("name", "  "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/skills/search"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/skills/category/INVALID_CATEGORY"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        UUID missingId = UUID.randomUUID();
        when(skillService.getSkillById(missingId))
            .thenThrow(new ResourceNotFoundException("Skill not found with id: " + missingId));
        mockMvc.perform(get("/api/v1/skills/{skillId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/skills/not-a-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateSkillAndDeleteSkillReturnExpectedStatuses() throws Exception {
        UUID skillId = UUID.randomUUID();
        when(skillService.updateSkill(eq(skillId), any(UpdateSkillRequest.class))).thenReturn(sampleSkill(skillId));

        mockMvc.perform(put("/api/v1/skills/{skillId}", skillId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "description": "Updated description" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.skillId").value(skillId.toString()));

        doNothing().when(skillService).deleteSkill(skillId);
        mockMvc.perform(delete("/api/v1/skills/{skillId}", skillId))
            .andExpect(status().isNoContent());
        verify(skillService).deleteSkill(skillId);

        UUID referencedId = UUID.randomUUID();
        doThrow(new ResourceConflictException("Cannot delete skill referenced by UserSkill"))
            .when(skillService).deleteSkill(referencedId);
        mockMvc.perform(delete("/api/v1/skills/{skillId}", referencedId))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }
}
