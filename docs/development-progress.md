# TalentSync — Development Progress (Skill Service Phase 2)

Branch: `feature/skill-service`

## Completed Steps
1. **Step 1:** Spring Boot `4.1.2` / Java `21` / Maven project setup under `skill-service/Skill-Service/`, aligned with User Service & Job Service.
2. **Step 2:** PostgreSQL datasource (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`), HikariCP pool settings, Hibernate dev logging, and `GET /api/v1/health` (`DataSource` check).
3. **Step 3:** Exact 5 ER entities (`Skill`, `UserSkill`, `CodeEvidence`, `TargetRole`, `RoleSkill`), `.gitkeep` cleanup, `.idea/compiler.xml` target `21` fix, Hibernate PostgreSQL DDL test.
4. **Step 4:** Aligned enums (`ProficiencyLevel`, `SkillCategory`, `EvidenceType`), 5 JPA repositories, and H2 `MODE=PostgreSQL` `@DataJpaTest` integration tests.
5. **Step 5:** 14 DTOs with Jakarta validation, forbidden candidate verification fields, `SkillServiceMapper` (MapStruct `ReportingPolicy.ERROR`), and validation/mapper tests.
6. **Step 6:** `GlobalExceptionHandler`, `ErrorResponseDto`, `SkillService`, `SkillController` (`/api/v1/skills`) with referential-integrity delete protection.
7. **Step 7:** `UserSkillService` and `UserSkillController` (`/api/v1/users/{userId}/skills`) preserving AI-verified fields.
8. **Step 8:** `TargetRoleService`, `TargetRoleController`, `RoleSkillService`, `RoleSkillController`.
9. **Step 9:** `CodeEvidenceService`, `CodeEvidenceController` (append-only persistence + retrieval endpoints).
10. **Step 10:** Approved `processed_analyses` durable idempotency table, nullable `user_skills.declared_level`, configurable verification threshold (`0.6`), `SkillAnalysisService`, `SkillAnalysisController` (`POST /api/v1/internal/skill-analysis-results`).
11. **Step 11:** Shared `ConfidenceScoreValidator`, `@Valid` container annotation cleanup (`HV000271` resolved), comprehensive boundary & repeated-analysis tests.
12. **Step 12:** Full-stack `SkillServiceEndToEndIntegrationTests` (TESTS A–F), documentation updates, and `mvnw.cmd clean verify`.

## Known Limitations & Future Work
- **Live PostgreSQL run pending:** `psql`/`pg_isready`/`postgres` are not installed in this environment and `127.0.0.1:5432` is unreachable from the sandbox; all DB integration tests ran on H2 `MODE=PostgreSQL`.
- **Deferred security:** Authentication/JWT/API Gateway authorization are deferred; path `userId` and `/api/v1/internal/**` endpoints must be secured before deployment.
- **Per-user evidence commit ownership:** `code_evidence` links `commit_id` + `skill_id` (no `user_id` column per ER diagram), so `GET /api/v1/users/{userId}/skills/{skillId}/evidence` returns evidence for `skillId` after verifying `UserSkill` exists until Repository/GitHub integration is added.
- **Deferred integrations:** Kafka, API Gateway, frontend, and Job Service integration are intentionally deferred.
