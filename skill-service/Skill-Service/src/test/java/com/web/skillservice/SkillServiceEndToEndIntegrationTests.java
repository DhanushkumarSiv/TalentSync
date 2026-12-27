package com.web.skillservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:skill_e2e_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "skill.verification.min-confidence-score=0.6"
})
class SkillServiceEndToEndIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void fullSkillServiceLifecycleFollowsErDiagramAndAllRules() throws Exception {
        // ============================================================
        // TEST A: Skill Catalogue
        // ============================================================
        String javaId = createAndExtractId(
            "/api/v1/skills",
            """
            { "skillName": "Java", "category": "PROGRAMMING_LANGUAGE", "description": "Core Java" }
            """,
            "skillId"
        );
        String dockerId = createAndExtractId(
            "/api/v1/skills",
            """
            { "skillName": "Docker", "category": "TOOL", "description": "Containerization" }
            """,
            "skillId"
        );
        String tempSkillId = createAndExtractId(
            "/api/v1/skills",
            """
            { "skillName": "TempSkill", "category": "OTHER", "description": "Removable" }
            """,
            "skillId"
        );

        // Duplicate skill name rejected (409)
        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "skillName": "java", "category": "PROGRAMMING_LANGUAGE" }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        // Retrieve all, by ID, search by name, filter by category
        mockMvc.perform(get("/api/v1/skills"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)));
        mockMvc.perform(get("/api/v1/skills/{id}", javaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.skillName").value("Java"));
        mockMvc.perform(get("/api/v1/skills/search").param("name", "jav"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/v1/skills/category/TOOL"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].skillName").value("Docker"));

        // Update skill
        mockMvc.perform(put("/api/v1/skills/{id}", javaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "description": "Modern Java 21" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description").value("Modern Java 21"));

        // Delete unreferenced skill succeeds
        mockMvc.perform(delete("/api/v1/skills/{id}", tempSkillId))
            .andExpect(status().isNoContent());

        // ============================================================
        // TEST B: UserSkill (self-declared, invariants, duplicate guard)
        // ============================================================
        UUID userId = UUID.randomUUID();

        // Candidate tries injecting verified=true / verifiedLevel / confidenceScore -> ignored!
        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "userId": "%s",
                      "skillId": "%s",
                      "declaredLevel": "INTERMEDIATE",
                      "verified": true,
                      "verifiedLevel": "EXPERT",
                      "confidenceScore": 1.0
                    }
                    """.formatted(userId, javaId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.declaredLevel").value("INTERMEDIATE"))
            .andExpect(jsonPath("$.verified").value(false))
            .andExpect(jsonPath("$.verifiedLevel").value(nullValue()))
            .andExpect(jsonPath("$.confidenceScore").value(nullValue()));

        // Duplicate UserSkill rejected (409)
        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "userId": "%s", "skillId": "%s", "declaredLevel": "ADVANCED" }
                    """.formatted(userId, javaId)))
            .andExpect(status().isConflict());

        // Retrieve and update declaredLevel
        mockMvc.perform(get("/api/v1/users/{userId}/skills", userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(put("/api/v1/users/{userId}/skills/{skillId}", userId, javaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "declaredLevel": "BEGINNER", "verified": true, "confidenceScore": 0.99 }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.declaredLevel").value("BEGINNER"))
            .andExpect(jsonPath("$.verified").value(false))
            .andExpect(jsonPath("$.confidenceScore").value(nullValue()));

        // Deleting referenced Skill blocked (409)
        mockMvc.perform(delete("/api/v1/skills/{id}", javaId))
            .andExpect(status().isConflict());

        // ============================================================
        // TEST C: TargetRole and RoleSkill
        // ============================================================
        String roleId = createAndExtractId(
            "/api/v1/target-roles",
            """
            { "roleName": "Backend Engineer", "description": "Build scalable services" }
            """,
            "roleId"
        );

        // Duplicate role name rejected (409)
        mockMvc.perform(post("/api/v1/target-roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "roleName": "backend engineer", "description": "Dup" }
                    """))
            .andExpect(status().isConflict());

        // Associate existing Skill with TargetRole
        mockMvc.perform(post("/api/v1/target-roles/{roleId}/skills", roleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "roleId": "%s", "skillId": "%s", "requiredLevel": "ADVANCED", "mandatory": true }
                    """.formatted(roleId, javaId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.skillName").value("Java"))
            .andExpect(jsonPath("$.mandatory").value(true));

        // Duplicate RoleSkill rejected (409)
        mockMvc.perform(post("/api/v1/target-roles/{roleId}/skills", roleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "roleId": "%s", "skillId": "%s", "requiredLevel": "EXPERT", "mandatory": false }
                    """.formatted(roleId, javaId)))
            .andExpect(status().isConflict());

        // Update requiredLevel and mandatory status
        mockMvc.perform(put("/api/v1/target-roles/{roleId}/skills/{skillId}", roleId, javaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "requiredLevel": "EXPERT", "mandatory": false }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiredLevel").value("EXPERT"))
            .andExpect(jsonPath("$.mandatory").value(false));

        // Retrieve role skills & block deleting referenced TargetRole (409)
        mockMvc.perform(get("/api/v1/target-roles/{roleId}/skills", roleId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(delete("/api/v1/target-roles/{roleId}", roleId))
            .andExpect(status().isConflict());

        // ============================================================
        // TEST D & E: AI Analysis Ingestion + CodeEvidence + Idempotency
        // ============================================================
        UUID analysis1 = UUID.randomUUID();
        UUID commit1 = UUID.randomUUID();
        String analysisPayload1 = """
            {
              "analysisId": "%s",
              "userId": "%s",
              "commitId": "%s",
              "commitHash": "sha111",
              "analysisTimestamp": "2026-12-27T10:00:00",
              "detectedSkills": [
                { "skillId": "%s", "detectedLevel": "ADVANCED", "confidenceScore": 0.90 },
                { "skillName": "Docker", "detectedLevel": "INTERMEDIATE", "confidenceScore": 0.75 }
              ],
              "evidence": [
                {
                  "skillId": "%s",
                  "filePath": "src/App.java",
                  "evidenceType": "CLASS_IMPLEMENTATION",
                  "evidenceDescription": "Spring Boot REST controller",
                  "confidenceScore": 0.90,
                  "verifiedAt": "2026-12-27T10:00:00"
                }
              ]
            }
            """.formatted(analysis1, userId, commit1, javaId, javaId);

        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(analysisPayload1))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.updatedSkillsCount").value(2))
            .andExpect(jsonPath("$.verifiedSkillsCount").value(2))
            .andExpect(jsonPath("$.evidenceRecordsCreated").value(1));

        // Duplicate analysisId rejected durably (409)
        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(analysisPayload1))
            .andExpect(status().isConflict());

        // Verify Java preserved declaredLevel=BEGINNER while verified=true & verifiedLevel=ADVANCED
        mockMvc.perform(get("/api/v1/users/{userId}/skills/{skillId}", userId, javaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.declaredLevel").value("BEGINNER"))
            .andExpect(jsonPath("$.verifiedLevel").value("ADVANCED"))
            .andExpect(jsonPath("$.verified").value(true))
            .andExpect(jsonPath("$.confidenceScore").value(0.9));

        // Verify AI-only Docker has declaredLevel=null & verified=true
        mockMvc.perform(get("/api/v1/users/{userId}/skills/{skillId}", userId, dockerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.declaredLevel").value(nullValue()))
            .andExpect(jsonPath("$.verified").value(true));

        // Second analysis appends historical evidence without overwriting first record
        UUID analysis2 = UUID.randomUUID();
        UUID commit2 = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "analysisId": "%s",
                      "userId": "%s",
                      "commitId": "%s",
                      "commitHash": "sha222",
                      "analysisTimestamp": "2026-12-27T11:00:00",
                      "detectedSkills": [
                        { "skillId": "%s", "detectedLevel": "EXPERT", "confidenceScore": 0.95 }
                      ],
                      "evidence": [
                        {
                          "skillId": "%s",
                          "filePath": "src/Service.java",
                          "evidenceType": "CODE_USAGE",
                          "evidenceDescription": "Advanced concurrency",
                          "confidenceScore": 0.95,
                          "verifiedAt": "2026-12-27T11:00:00"
                        }
                      ]
                    }
                    """.formatted(analysis2, userId, commit2, javaId, javaId)))
            .andExpect(status().isCreated());

        // Retrieve historical evidence by user skill and by commit
        MvcResult commitEv = mockMvc.perform(get("/api/v1/internal/commits/{commitId}/evidence", commit1))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andReturn();
        String evidenceId = extractJsonString(commitEv.getResponse().getContentAsString(), "evidenceId");

        mockMvc.perform(get("/api/v1/internal/code-evidence/{evidenceId}", evidenceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.commitId").value(commit1.toString()));

        mockMvc.perform(get("/api/v1/users/{userId}/skills/{skillId}/evidence", userId, javaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));

        // Delete UserSkill assignment without deleting master Skill
        mockMvc.perform(delete("/api/v1/users/{userId}/skills/{skillId}", userId, dockerId))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/skills/{id}", dockerId))
            .andExpect(status().isOk());

        // ============================================================
        // TEST F: Validation and Exceptions
        // ============================================================
        mockMvc.perform(get("/api/v1/skills/not-a-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()));

        mockMvc.perform(get("/api/v1/skills/{id}", UUID.randomUUID()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/users/{userId}/skills", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "userId": "%s", "skillId": "%s", "declaredLevel": "MASTER" }
                    """.formatted(userId, dockerId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/internal/skill-analysis-results")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "analysisId": "%s",
                      "userId": "%s",
                      "commitId": "%s",
                      "commitHash": "sha999",
                      "analysisTimestamp": "2026-12-27T12:00:00",
                      "detectedSkills": [
                        { "skillId": "%s", "detectedLevel": "ADVANCED", "confidenceScore": 1.25 }
                      ],
                      "evidence": []
                    }
                    """.formatted(UUID.randomUUID(), userId, UUID.randomUUID(), javaId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    private String createAndExtractId(String path, String jsonBody, String idField) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody))
            .andExpect(status().isCreated())
            .andReturn();
        return extractJsonString(result.getResponse().getContentAsString(), idField);
    }

    private String extractJsonString(String json, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("Field '" + fieldName + "' not found in JSON: " + json);
        }
        return matcher.group(1);
    }
}
