# TalentSync — Testing Guide (Skill Service)

## Prerequisites
- JDK 21
- Maven Wrapper (`mvnw.cmd` on Windows, `./mvnw` on Linux/macOS)
- PostgreSQL running locally on `localhost:5432` with database `skill_db` for live runtime verification (not required for automated unit / H2-mode integration tests)

## Test Configurations
- `src/test/resources/application-test.yaml`: Isolated `test` profile for `SkillServiceApplicationTests` (`skill_db_test`, `allow_jdbc_metadata_access: false`, `ddl-auto: none`, `hikari.initialization-fail-timeout: -1`, `server.port: 0`).
- Test-scoped `com.h2database:h2` (`2.4.240`): Used exclusively by `@DataJpaTest` and `@SpringBootTest` integration tests in `MODE=PostgreSQL` (`ddl-auto=create-drop`). PostgreSQL remains the sole runtime database in `src/main/resources/application.yaml`.

## Running Tests

Standard:
```powershell
cd skill-service\Skill-Service
.\mvnw.cmd clean verify
```

In an offline/sandboxed Windows environment:
```powershell
.\mvnw.cmd -o -Daether.syncContext.named.factory=noop clean verify -DargLine=-javaagent:<path-to-m2>\net\bytebuddy\byte-buddy-agent\1.18.15\byte-buddy-agent-1.18.15.jar
```

## Test Coverage Summary
- **Entities & Schema DDL:** `EntityMappingAndSchemaTests` (UUID PKs, constraints, enums, no `VerifiedSkill`, Hibernate 7.4 PostgreSQL DDL export)
- **Repositories (`@DataJpaTest`):** `SkillRepositoriesIntegrationTests` (CRUD, derived queries, ordering, unique constraints)
- **DTOs & MapStruct:** `DtoValidationAndMapperTests` (validation rules, candidate forbidden fields, `SkillServiceMapperImpl`)
- **Services (Mockito + `@DataJpaTest`):** `SkillServiceTests`, `UserSkillServiceTests`, `TargetRoleServiceTests`, `RoleSkillServiceTests`, `CodeEvidenceServiceTests`, `SkillAnalysisServiceTests`, `SkillAnalysisIntegrationTests`, `ConfidenceScoreAndVerificationTests`
- **Controllers (`MockMvc`):** `HealthControllerTests`, `SkillControllerTests`, `UserSkillControllerTests`, `TargetRoleControllerTests`, `RoleSkillControllerTests`, `CodeEvidenceControllerTests`, `SkillAnalysisControllerTests`
- **Full-Stack E2E (`@SpringBootTest` + `@AutoConfigureMockMvc`):** `SkillServiceEndToEndIntegrationTests` (TESTS A–F covering all 5 ER entities, AI ingestion, idempotency, history preservation, and validation/error handling)
- **Context Load:** `SkillServiceApplicationTests`

## Live PostgreSQL Verification
```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/skill_db"
$env:DB_USERNAME = "<pg-user>"
$env:DB_PASSWORD = "<pg-password>"
cd skill-service\Skill-Service
.\mvnw.cmd spring-boot:run
```
Verify health:
```powershell
curl.exe -i http://localhost:8083/api/v1/health
```
*(In the sandbox, `psql`/`pg_isready`/`postgres` are unavailable and `127.0.0.1:5432` is unreachable, so live PostgreSQL testing must be executed locally before merging.)*
