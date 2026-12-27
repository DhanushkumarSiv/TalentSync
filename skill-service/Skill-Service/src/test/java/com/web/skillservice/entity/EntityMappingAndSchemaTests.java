package com.web.skillservice.entity;

import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.tool.schema.spi.SchemaManagementToolCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityMappingAndSchemaTests {

    @Test
    void noSeparateVerifiedSkillEntityExists() {
        assertThrows(
            ClassNotFoundException.class,
            () -> Class.forName("com.web.skillservice.entity.VerifiedSkill")
        );
    }

    @Test
    void declaredUserSkillDoesNotAutoVerify() {
        Skill skill = Skill.builder()
            .skillName("Java")
            .category(SkillCategory.PROGRAMMING_LANGUAGE)
            .description("Core Java")
            .build();

        UserSkill viaNoArgs = new UserSkill();
        assertFalse(viaNoArgs.isVerified());
        assertNull(viaNoArgs.getVerifiedLevel());
        assertNull(viaNoArgs.getConfidenceScore());

        UserSkill viaBuilder = UserSkill.builder()
            .userId(UUID.randomUUID())
            .skill(skill)
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .build();
        assertFalse(viaBuilder.isVerified());
        assertNull(viaBuilder.getVerifiedLevel());
        assertNull(viaBuilder.getConfidenceScore());
    }

    @Test
    void allFiveEntitiesHaveUuidPrimaryKeysAndExpectedConstraints() throws NoSuchFieldException {
        assertUuidPrimaryKey(Skill.class, "skillId");
        assertUuidPrimaryKey(UserSkill.class, "userSkillId");
        assertUuidPrimaryKey(CodeEvidence.class, "evidenceId");
        assertUuidPrimaryKey(TargetRole.class, "roleId");
        assertUuidPrimaryKey(RoleSkill.class, "roleSkillId");

        // External references must be UUID, not JPA entity associations
        assertExternalUuidField(UserSkill.class, "userId");
        assertExternalUuidField(CodeEvidence.class, "commitId");

        // Unique constraints preventing duplicates
        assertUniqueColumn(Skill.class, "skillName");
        assertUniqueColumn(TargetRole.class, "roleName");
        assertTableUniqueConstraint(UserSkill.class, "uk_user_skills_user_skill", List.of("user_id", "skill_id"));
        assertTableUniqueConstraint(RoleSkill.class, "uk_role_skills_role_skill", List.of("role_id", "skill_id"));

        // Lazy ManyToOne relationships
        assertLazyManyToOne(UserSkill.class, "skill", Skill.class);
        assertLazyManyToOne(CodeEvidence.class, "skill", Skill.class);
        assertLazyManyToOne(RoleSkill.class, "targetRole", TargetRole.class);
        assertLazyManyToOne(RoleSkill.class, "skill", Skill.class);

        // String enum mappings
        assertStringEnum(Skill.class, "category", SkillCategory.class);
        assertStringEnum(UserSkill.class, "declaredLevel", ProficiencyLevel.class);
        assertStringEnum(UserSkill.class, "verifiedLevel", ProficiencyLevel.class);
        assertStringEnum(CodeEvidence.class, "evidenceType", EvidenceType.class);
        assertStringEnum(RoleSkill.class, "requiredLevel", ProficiencyLevel.class);
    }

    @Test
    void hibernateGeneratesValidPostgreSqlSchemaDdl(@TempDir Path tempDir) throws IOException {
        Path ddlFile = tempDir.resolve("skill-service-schema.sql");

        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
            .applySetting(AvailableSettings.JAKARTA_JDBC_DRIVER, "org.postgresql.Driver")
            .applySetting(AvailableSettings.DIALECT, "org.hibernate.dialect.PostgreSQLDialect")
            .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
            .build();

        try {
            Metadata metadata = new MetadataSources(registry)
                .addAnnotatedClass(Skill.class)
                .addAnnotatedClass(UserSkill.class)
                .addAnnotatedClass(CodeEvidence.class)
                .addAnnotatedClass(TargetRole.class)
                .addAnnotatedClass(RoleSkill.class)
                .addAnnotatedClass(ProcessedAnalysis.class)
                .buildMetadata();

            Map<String, Object> config = new HashMap<>();
            config.put(AvailableSettings.JAKARTA_HBM2DDL_SCRIPTS_ACTION, "create");
            config.put(AvailableSettings.JAKARTA_HBM2DDL_SCRIPTS_CREATE_TARGET, ddlFile.toString());
            config.put(AvailableSettings.FORMAT_SQL, true);

            SchemaManagementToolCoordinator.process(metadata, registry, config, null);
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }

        String ddl = Files.readString(ddlFile).toLowerCase();

        // All 6 tables present (5 ER entities + approved processed_analyses idempotency table)
        assertTrue(ddl.contains("create table skills"));
        assertTrue(ddl.contains("create table user_skills"));
        assertTrue(ddl.contains("create table code_evidence"));
        assertTrue(ddl.contains("create table target_roles"));
        assertTrue(ddl.contains("create table role_skills"));
        assertTrue(ddl.contains("create table processed_analyses"));
        assertFalse(ddl.contains("verified_skill"));

        // declared_level is nullable for AI-detected skills without candidate self-declaration
        assertTrue(ddl.contains("declared_level varchar(30) check"));
        assertFalse(ddl.contains("declared_level varchar(30) not null"));
        assertTrue(ddl.contains("analysis_id uuid not null"));

        // UUID keys & TEXT columns
        assertTrue(ddl.contains("skill_id uuid not null"));
        assertTrue(ddl.contains("user_skill_id uuid not null"));
        assertTrue(ddl.contains("evidence_id uuid not null"));
        assertTrue(ddl.contains("role_id uuid not null"));
        assertTrue(ddl.contains("role_skill_id uuid not null"));
        assertTrue(ddl.contains("user_id uuid not null"));
        assertTrue(ddl.contains("commit_id uuid not null"));
        assertTrue(ddl.contains("text"));

        // Unique constraints & foreign keys
        assertTrue(ddl.contains("skill_name varchar(100) not null unique"));
        assertTrue(ddl.contains("role_name varchar(150) not null unique"));
        assertTrue(ddl.contains("constraint uk_user_skills_user_skill unique (user_id, skill_id)"));
        assertTrue(ddl.contains("constraint uk_role_skills_role_skill unique (role_id, skill_id)"));
        assertTrue(ddl.contains("fk_user_skills_skill"));
        assertTrue(ddl.contains("fk_code_evidence_skill"));
        assertTrue(ddl.contains("fk_role_skills_target_role"));
        assertTrue(ddl.contains("fk_role_skills_skill"));

        // Indexes
        assertTrue(ddl.contains("idx_skills_category"));
        assertTrue(ddl.contains("idx_user_skills_user_id"));
        assertTrue(ddl.contains("idx_user_skills_skill_id"));
        assertTrue(ddl.contains("idx_user_skills_verified"));
        assertTrue(ddl.contains("idx_code_evidence_commit_id"));
        assertTrue(ddl.contains("idx_code_evidence_skill_id"));
        assertTrue(ddl.contains("idx_code_evidence_evidence_type"));
        assertTrue(ddl.contains("idx_role_skills_role_id"));
        assertTrue(ddl.contains("idx_role_skills_skill_id"));
    }

    private void assertUuidPrimaryKey(Class<?> entityClass, String fieldName) throws NoSuchFieldException {
        Field field = entityClass.getDeclaredField(fieldName);
        assertSame(UUID.class, field.getType());
        assertNotNull(field.getAnnotation(Id.class));
        GeneratedValue generatedValue = field.getAnnotation(GeneratedValue.class);
        assertNotNull(generatedValue);
        assertEquals(GenerationType.UUID, generatedValue.strategy());
    }

    private void assertExternalUuidField(Class<?> entityClass, String fieldName) throws NoSuchFieldException {
        Field field = entityClass.getDeclaredField(fieldName);
        assertSame(UUID.class, field.getType());
        assertNull(field.getAnnotation(ManyToOne.class));
        Column column = field.getAnnotation(Column.class);
        assertNotNull(column);
        assertFalse(column.nullable());
    }

    private void assertUniqueColumn(Class<?> entityClass, String fieldName) throws NoSuchFieldException {
        Field field = entityClass.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertNotNull(column);
        assertTrue(column.unique());
        assertFalse(column.nullable());
    }

    private void assertTableUniqueConstraint(Class<?> entityClass, String name, List<String> columns) {
        Table table = entityClass.getAnnotation(Table.class);
        assertNotNull(table);
        boolean found = false;
        for (UniqueConstraint uc : table.uniqueConstraints()) {
            if (uc.name().equals(name) && List.of(uc.columnNames()).equals(columns)) {
                found = true;
                break;
            }
        }
        assertTrue(found, () -> "Missing unique constraint " + name + " on " + entityClass.getSimpleName());
    }

    private void assertLazyManyToOne(Class<?> entityClass, String fieldName, Class<?> targetType) throws NoSuchFieldException {
        Field field = entityClass.getDeclaredField(fieldName);
        assertSame(targetType, field.getType());
        ManyToOne manyToOne = field.getAnnotation(ManyToOne.class);
        assertNotNull(manyToOne);
        assertEquals(FetchType.LAZY, manyToOne.fetch());
        assertFalse(manyToOne.optional());
    }

    private void assertStringEnum(Class<?> entityClass, String fieldName, Class<? extends Enum<?>> enumType) throws NoSuchFieldException {
        Field field = entityClass.getDeclaredField(fieldName);
        assertSame(enumType, field.getType());
        Enumerated enumerated = field.getAnnotation(Enumerated.class);
        assertNotNull(enumerated);
        assertEquals(EnumType.STRING, enumerated.value());
    }
}
