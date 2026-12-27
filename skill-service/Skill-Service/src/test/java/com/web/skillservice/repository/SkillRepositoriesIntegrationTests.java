package com.web.skillservice.repository;

import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.RoleSkill;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:skill_db_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false"
})
class SkillRepositoriesIntegrationTests {

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private UserSkillRepository userSkillRepository;

    @Autowired
    private CodeEvidenceRepository codeEvidenceRepository;

    @Autowired
    private TargetRoleRepository targetRoleRepository;

    @Autowired
    private RoleSkillRepository roleSkillRepository;

    private Skill saveSkill(String name, SkillCategory category) {
        return skillRepository.saveAndFlush(Skill.builder()
            .skillName(name)
            .category(category)
            .description(name + " description")
            .build());
    }

    @Test
    void skillRepositorySupportsLookupsSearchCategoryAndRejectsDuplicates() {
        Skill java = saveSkill("Java", SkillCategory.PROGRAMMING_LANGUAGE);
        saveSkill("Spring Boot", SkillCategory.FRAMEWORK);
        saveSkill("JavaScript", SkillCategory.PROGRAMMING_LANGUAGE);

        assertNotNull(java.getSkillId());
        assertTrue(skillRepository.findById(java.getSkillId()).isPresent());
        assertTrue(skillRepository.findBySkillNameIgnoreCase("java").isPresent());
        assertTrue(skillRepository.existsBySkillNameIgnoreCase("JAVA"));
        assertFalse(skillRepository.existsBySkillNameIgnoreCase("Rust"));

        List<Skill> javaSearch = skillRepository.findBySkillNameContainingIgnoreCase("java");
        assertEquals(2, javaSearch.size());

        List<Skill> frameworks = skillRepository.findByCategory(SkillCategory.FRAMEWORK);
        assertEquals(1, frameworks.size());
        assertEquals("Spring Boot", frameworks.get(0).getSkillName());

        assertThrows(DataIntegrityViolationException.class, () -> saveSkill("Java", SkillCategory.OTHER));
    }

    @Test
    void userSkillRepositorySupportsQueriesVerificationFlagsAndRejectsDuplicates() {
        Skill java = saveSkill("Java", SkillCategory.PROGRAMMING_LANGUAGE);
        Skill postgres = saveSkill("PostgreSQL", SkillCategory.DATABASE);
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        UserSkill declaredOnly = userSkillRepository.saveAndFlush(UserSkill.builder()
            .userId(user1)
            .skill(java)
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .build());

        assertFalse(declaredOnly.isVerified());
        assertNull(declaredOnly.getVerifiedLevel());

        UserSkill verified = userSkillRepository.saveAndFlush(UserSkill.builder()
            .userId(user1)
            .skill(postgres)
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .verifiedLevel(ProficiencyLevel.ADVANCED)
            .verified(true)
            .confidenceScore(0.92f)
            .build());

        userSkillRepository.saveAndFlush(UserSkill.builder()
            .userId(user2)
            .skill(java)
            .declaredLevel(ProficiencyLevel.BEGINNER)
            .build());

        assertEquals(2, userSkillRepository.findByUserId(user1).size());
        assertEquals(2, userSkillRepository.findBySkillSkillId(java.getSkillId()).size());
        assertTrue(userSkillRepository.findByUserIdAndSkillSkillId(user1, java.getSkillId()).isPresent());
        assertTrue(userSkillRepository.existsByUserIdAndSkillSkillId(user1, postgres.getSkillId()));
        assertFalse(userSkillRepository.existsByUserIdAndSkillSkillId(user2, postgres.getSkillId()));

        List<UserSkill> verifiedRecords = userSkillRepository.findByVerified(true);
        assertEquals(1, verifiedRecords.size());
        assertEquals(verified.getUserSkillId(), verifiedRecords.get(0).getUserSkillId());
        assertEquals(2, userSkillRepository.findByVerified(false).size());
        assertEquals(1, userSkillRepository.findByUserIdAndVerified(user1, false).size());

        assertThrows(DataIntegrityViolationException.class, () -> userSkillRepository.saveAndFlush(
            UserSkill.builder()
                .userId(user1)
                .skill(java)
                .declaredLevel(ProficiencyLevel.EXPERT)
                .build()
        ));
    }

    @Test
    void codeEvidenceRepositorySupportsLookupsByIdCommitAndSkill() {
        Skill java = saveSkill("Java", SkillCategory.PROGRAMMING_LANGUAGE);
        Skill docker = saveSkill("Docker", SkillCategory.TOOL);
        UUID commit1 = UUID.randomUUID();
        UUID commit2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        CodeEvidence ev1 = codeEvidenceRepository.saveAndFlush(CodeEvidence.builder()
            .commitId(commit1)
            .skill(java)
            .filePath("src/main/java/App.java")
            .evidenceType(EvidenceType.CLASS_IMPLEMENTATION)
            .evidenceDescription("Implemented Spring Boot service class")
            .confidenceScore(0.88f)
            .verifiedAt(now)
            .build());

        codeEvidenceRepository.saveAndFlush(CodeEvidence.builder()
            .commitId(commit1)
            .skill(docker)
            .filePath("Dockerfile")
            .evidenceType(EvidenceType.CONFIGURATION)
            .evidenceDescription("Multi-stage Docker build")
            .confidenceScore(0.95f)
            .verifiedAt(now)
            .build());

        codeEvidenceRepository.saveAndFlush(CodeEvidence.builder()
            .commitId(commit2)
            .skill(java)
            .filePath("src/main/java/Helper.java")
            .evidenceType(EvidenceType.FUNCTION_IMPLEMENTATION)
            .evidenceDescription("Utility stream pipeline")
            .confidenceScore(0.75f)
            .verifiedAt(now)
            .build());

        assertTrue(codeEvidenceRepository.findById(ev1.getEvidenceId()).isPresent());
        assertEquals(2, codeEvidenceRepository.findByCommitId(commit1).size());
        assertEquals(2, codeEvidenceRepository.findBySkillSkillId(java.getSkillId()).size());
        List<CodeEvidence> commit1Java = codeEvidenceRepository.findByCommitIdAndSkillSkillId(commit1, java.getSkillId());
        assertEquals(1, commit1Java.size());
        assertEquals(EvidenceType.CLASS_IMPLEMENTATION, commit1Java.get(0).getEvidenceType());

        // Multiple historical evidence records for the same commit/skill are preserved and ordered newest-first
        CodeEvidence laterEvidence = codeEvidenceRepository.saveAndFlush(CodeEvidence.builder()
            .commitId(commit1)
            .skill(java)
            .filePath("src/main/java/AppV2.java")
            .evidenceType(EvidenceType.CODE_USAGE)
            .evidenceDescription("Refactored Java implementation")
            .confidenceScore(0.93f)
            .verifiedAt(now.plusMinutes(5))
            .build());

        List<CodeEvidence> orderedForSkill = codeEvidenceRepository.findBySkillSkillIdOrderByVerifiedAtDesc(java.getSkillId());
        assertEquals(3, orderedForSkill.size());
        assertEquals(laterEvidence.getEvidenceId(), orderedForSkill.get(0).getEvidenceId());

        List<CodeEvidence> orderedForCommit = codeEvidenceRepository.findByCommitIdOrderByVerifiedAtDesc(commit1);
        assertEquals(3, orderedForCommit.size());
        assertEquals(laterEvidence.getEvidenceId(), orderedForCommit.get(0).getEvidenceId());
    }

    @Test
    void targetRoleAndRoleSkillRepositoriesSupportLookupsAndRejectDuplicates() {
        Skill java = saveSkill("Java", SkillCategory.PROGRAMMING_LANGUAGE);
        Skill postgres = saveSkill("PostgreSQL", SkillCategory.DATABASE);

        TargetRole backend = targetRoleRepository.saveAndFlush(TargetRole.builder()
            .roleName("Backend Engineer")
            .description("Server-side API and database engineering")
            .build());

        assertTrue(targetRoleRepository.findById(backend.getRoleId()).isPresent());
        assertTrue(targetRoleRepository.findByRoleNameIgnoreCase("backend engineer").isPresent());
        assertTrue(targetRoleRepository.existsByRoleNameIgnoreCase("BACKEND ENGINEER"));
        assertFalse(targetRoleRepository.existsByRoleNameIgnoreCase("Mobile Engineer"));

        roleSkillRepository.saveAndFlush(RoleSkill.builder()
            .targetRole(backend)
            .skill(java)
            .requiredLevel(ProficiencyLevel.ADVANCED)
            .mandatory(true)
            .build());

        roleSkillRepository.saveAndFlush(RoleSkill.builder()
            .targetRole(backend)
            .skill(postgres)
            .requiredLevel(ProficiencyLevel.INTERMEDIATE)
            .mandatory(false)
            .build());

        assertEquals(2, roleSkillRepository.findByTargetRoleRoleId(backend.getRoleId()).size());
        assertEquals(1, roleSkillRepository.findBySkillSkillId(java.getSkillId()).size());
        assertTrue(roleSkillRepository.findByTargetRoleRoleIdAndSkillSkillId(backend.getRoleId(), java.getSkillId()).isPresent());
        assertTrue(roleSkillRepository.existsByTargetRoleRoleIdAndSkillSkillId(backend.getRoleId(), postgres.getSkillId()));

        assertThrows(DataIntegrityViolationException.class, () -> roleSkillRepository.saveAndFlush(
            RoleSkill.builder()
                .targetRole(backend)
                .skill(java)
                .requiredLevel(ProficiencyLevel.EXPERT)
                .mandatory(true)
                .build()
        ));
    }

    @Test
    void targetRoleRepositoryRejectsDuplicateRoleName() {
        targetRoleRepository.saveAndFlush(TargetRole.builder()
            .roleName("Backend Engineer")
            .description("Server-side API and database engineering")
            .build());

        assertThrows(DataIntegrityViolationException.class, () -> targetRoleRepository.saveAndFlush(
            TargetRole.builder()
                .roleName("Backend Engineer")
                .description("Duplicate role")
                .build()
        ));
    }
}
