package com.web.skillservice.dto;

import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.RoleSkill;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtoValidationAndMapperTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;
    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        validatorFactory.close();
    }

    @Test
    void candidateUserSkillDtosExcludeVerificationAndEvidenceFields() {
        List<String> forbiddenFields = List.of(
            "verified", "verifiedLevel", "confidenceScore",
            "commitId", "filePath", "evidenceType", "evidenceDescription", "verifiedAt"
        );
        for (String field : forbiddenFields) {
            assertThrows(NoSuchFieldException.class, () -> AddUserSkillRequest.class.getDeclaredField(field));
            assertThrows(NoSuchFieldException.class, () -> UpdateUserSkillRequest.class.getDeclaredField(field));
        }
        assertThrows(NoSuchFieldException.class, () -> UpdateUserSkillRequest.class.getDeclaredField("userId"));
        assertThrows(NoSuchFieldException.class, () -> UpdateUserSkillRequest.class.getDeclaredField("skillId"));
    }

    @Test
    void skillDtoValidationAndMappingWork() {
        CreateSkillRequest invalid = new CreateSkillRequest();
        invalid.setSkillName("   ");
        Set<String> invalidFields = violationPaths(validator.validate(invalid));
        assertTrue(invalidFields.containsAll(List.of("skillName", "category")));

        CreateSkillRequest valid = new CreateSkillRequest();
        valid.setSkillName("Java");
        valid.setCategory(SkillCategory.PROGRAMMING_LANGUAGE);
        valid.setDescription("Object-oriented JVM language");
        assertTrue(validator.validate(valid).isEmpty());

        Skill entity = mapper.toEntity(valid);
        assertNull(entity.getSkillId());
        assertEquals("Java", entity.getSkillName());
        assertEquals(SkillCategory.PROGRAMMING_LANGUAGE, entity.getCategory());

        entity.setSkillId(UUID.randomUUID());
        UpdateSkillRequest update = new UpdateSkillRequest();
        update.setDescription("Updated description");
        mapper.updateEntityFromDto(update, entity);
        assertEquals("Java", entity.getSkillName());
        assertEquals("Updated description", entity.getDescription());

        UpdateSkillRequest blankUpdate = new UpdateSkillRequest();
        blankUpdate.setSkillName("  ");
        assertTrue(violationPaths(validator.validate(blankUpdate)).contains("skillName"));

        SkillResponse response = mapper.toResponse(entity);
        assertEquals(entity.getSkillId(), response.getSkillId());
        assertEquals("Java", response.getSkillName());
        assertEquals(SkillCategory.PROGRAMMING_LANGUAGE, response.getCategory());
    }

    @Test
    void userSkillDtoValidationAndMappingPreserveVerificationInvariants() {
        assertTrue(violationPaths(validator.validate(new AddUserSkillRequest()))
            .containsAll(List.of("userId", "skillId", "declaredLevel")));
        assertTrue(violationPaths(validator.validate(new UpdateUserSkillRequest()))
            .contains("declaredLevel"));

        AddUserSkillRequest add = new AddUserSkillRequest();
        add.setUserId(UUID.randomUUID());
        add.setSkillId(UUID.randomUUID());
        add.setDeclaredLevel(ProficiencyLevel.INTERMEDIATE);
        assertTrue(validator.validate(add).isEmpty());

        UserSkill entity = mapper.toEntity(add);
        assertNull(entity.getUserSkillId());
        assertEquals(add.getUserId(), entity.getUserId());
        assertEquals(ProficiencyLevel.INTERMEDIATE, entity.getDeclaredLevel());
        assertFalse(entity.isVerified());
        assertNull(entity.getVerifiedLevel());
        assertNull(entity.getConfidenceScore());

        Skill skill = Skill.builder()
            .skillId(add.getSkillId())
            .skillName("PostgreSQL")
            .category(SkillCategory.DATABASE)
            .build();
        entity.setUserSkillId(UUID.randomUUID());
        entity.setSkill(skill);
        entity.setVerified(true);
        entity.setVerifiedLevel(ProficiencyLevel.ADVANCED);
        entity.setConfidenceScore(0.91f);

        UpdateUserSkillRequest update = new UpdateUserSkillRequest();
        update.setDeclaredLevel(ProficiencyLevel.EXPERT);
        mapper.updateEntityFromDto(update, entity);

        assertEquals(ProficiencyLevel.EXPERT, entity.getDeclaredLevel());
        assertTrue(entity.isVerified());
        assertEquals(ProficiencyLevel.ADVANCED, entity.getVerifiedLevel());
        assertEquals(0.91f, entity.getConfidenceScore());

        UserSkillResponse response = mapper.toResponse(entity);
        assertEquals(entity.getUserSkillId(), response.getUserSkillId());
        assertEquals(skill.getSkillId(), response.getSkillId());
        assertEquals("PostgreSQL", response.getSkillName());
        assertEquals(SkillCategory.DATABASE, response.getCategory());
        assertEquals(ProficiencyLevel.EXPERT, response.getDeclaredLevel());
        assertEquals(ProficiencyLevel.ADVANCED, response.getVerifiedLevel());
        assertTrue(response.isVerified());
        assertEquals(0.91f, response.getConfidenceScore());
    }

    @ParameterizedTest
    @ValueSource(floats = {0.0f, 0.5f, 1.0f})
    void codeEvidenceValidConfidenceScoresPass(float score) {
        CodeEvidenceRequest request = validCodeEvidenceRequest(score);
        assertTrue(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(floats = {-0.01f, -1.0f, 1.01f, 2.0f})
    void codeEvidenceOutOfRangeConfidenceScoresFail(float score) {
        CodeEvidenceRequest request = validCodeEvidenceRequest(score);
        assertTrue(violationPaths(validator.validate(request)).contains("confidenceScore"));
    }

    @Test
    void codeEvidenceMappingAndRequiredFieldsWork() {
        assertTrue(violationPaths(validator.validate(new CodeEvidenceRequest()))
            .containsAll(List.of("commitId", "skillId", "filePath", "evidenceType", "confidenceScore", "verifiedAt")));

        CodeEvidenceRequest request = validCodeEvidenceRequest(0.85f);
        CodeEvidence entity = mapper.toEntity(request);
        assertNull(entity.getEvidenceId());
        assertEquals(request.getCommitId(), entity.getCommitId());
        assertEquals(EvidenceType.CODE_USAGE, entity.getEvidenceType());
        assertEquals(0.85f, entity.getConfidenceScore());

        Skill skill = Skill.builder().skillId(request.getSkillId()).skillName("Java").build();
        entity.setEvidenceId(UUID.randomUUID());
        entity.setSkill(skill);

        CodeEvidenceResponse response = mapper.toResponse(entity);
        assertEquals(entity.getEvidenceId(), response.getEvidenceId());
        assertEquals(skill.getSkillId(), response.getSkillId());
        assertEquals("Java", response.getSkillName());
        assertEquals(request.getVerifiedAt(), response.getVerifiedAt());
    }

    @Test
    void targetRoleAndRoleSkillValidationAndMappingWork() {
        assertTrue(violationPaths(validator.validate(new CreateTargetRoleRequest())).contains("roleName"));
        assertTrue(violationPaths(validator.validate(new CreateRoleSkillRequest()))
            .containsAll(List.of("roleId", "skillId", "requiredLevel", "mandatory")));

        CreateTargetRoleRequest roleReq = new CreateTargetRoleRequest();
        roleReq.setRoleName("Backend Engineer");
        roleReq.setDescription("Build APIs");
        assertTrue(validator.validate(roleReq).isEmpty());

        TargetRole role = mapper.toEntity(roleReq);
        role.setRoleId(UUID.randomUUID());
        TargetRoleResponse roleResp = mapper.toResponse(role);
        assertEquals(role.getRoleId(), roleResp.getRoleId());
        assertEquals("Backend Engineer", roleResp.getRoleName());

        UpdateTargetRoleRequest roleUpdate = new UpdateTargetRoleRequest();
        roleUpdate.setRoleName("Staff Backend Engineer");
        mapper.updateEntityFromDto(roleUpdate, role);
        assertEquals("Staff Backend Engineer", role.getRoleName());
        assertEquals("Build APIs", role.getDescription());

        CreateRoleSkillRequest rsReq = new CreateRoleSkillRequest();
        rsReq.setRoleId(role.getRoleId());
        rsReq.setSkillId(UUID.randomUUID());
        rsReq.setRequiredLevel(ProficiencyLevel.ADVANCED);
        rsReq.setMandatory(true);
        assertTrue(validator.validate(rsReq).isEmpty());

        RoleSkill rs = mapper.toEntity(rsReq);
        assertNull(rs.getRoleSkillId());
        assertEquals(ProficiencyLevel.ADVANCED, rs.getRequiredLevel());
        assertTrue(rs.isMandatory());

        Skill skill = Skill.builder().skillId(rsReq.getSkillId()).skillName("Spring Boot").build();
        rs.setRoleSkillId(UUID.randomUUID());
        rs.setTargetRole(role);
        rs.setSkill(skill);

        UpdateRoleSkillRequest rsUpdate = new UpdateRoleSkillRequest();
        rsUpdate.setMandatory(false);
        mapper.updateEntityFromDto(rsUpdate, rs);
        assertEquals(ProficiencyLevel.ADVANCED, rs.getRequiredLevel());
        assertFalse(rs.isMandatory());

        RoleSkillResponse rsResp = mapper.toResponse(rs);
        assertEquals(rs.getRoleSkillId(), rsResp.getRoleSkillId());
        assertEquals(role.getRoleId(), rsResp.getRoleId());
        assertEquals("Staff Backend Engineer", rsResp.getRoleName());
        assertEquals(skill.getSkillId(), rsResp.getSkillId());
        assertEquals("Spring Boot", rsResp.getSkillName());
    }

    private CodeEvidenceRequest validCodeEvidenceRequest(float score) {
        CodeEvidenceRequest request = new CodeEvidenceRequest();
        request.setCommitId(UUID.randomUUID());
        request.setSkillId(UUID.randomUUID());
        request.setFilePath("src/main/java/Service.java");
        request.setEvidenceType(EvidenceType.CODE_USAGE);
        request.setEvidenceDescription("Uses Spring WebMVC");
        request.setConfidenceScore(score);
        request.setVerifiedAt(LocalDateTime.now());
        return request;
    }

    private <T> Set<String> violationPaths(Set<ConstraintViolation<T>> violations) {
        return violations.stream()
            .map(v -> v.getPropertyPath().toString())
            .collect(Collectors.toSet());
    }
}
