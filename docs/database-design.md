# TalentSync — Database Design (Skill Service)

- **Database:** PostgreSQL (`skill_db`, configured via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; never hardcoded).
- **ORM:** Spring Data JPA + Hibernate ORM `7.4.13.Final`.
- **SQL Logging (dev):** `show-sql: true`, `format_sql: true`, `org.hibernate.SQL: DEBUG`, `org.hibernate.orm.jdbc.bind: TRACE`.
- **Numeric Representation:** `confidence_score` uses PostgreSQL `float4` (`REAL`, 32-bit IEEE 754 float) matching the ER diagram's `Float`. Validated to be finite within `[0.0, 1.0]`.

---

## Tables

### 1. `skills` (`Skill`)
- `skill_id` `UUID PRIMARY KEY` (`GenerationType.UUID`)
- `skill_name` `VARCHAR(100) NOT NULL UNIQUE`
- `category` `VARCHAR(50) NOT NULL` (`CHECK` enum: `PROGRAMMING_LANGUAGE`, `FRAMEWORK`, `DATABASE`, `TOOL`, `CLOUD`, `OTHER`) — indexed (`idx_skills_category`)
- `description` `TEXT`

### 2. `user_skills` (`UserSkill`)
- `user_skill_id` `UUID PRIMARY KEY` (`GenerationType.UUID`)
- `user_id` `UUID NOT NULL` — external reference to User Service (no cross-service FK) — indexed (`idx_user_skills_user_id`)
- `skill_id` `UUID NOT NULL` — FK `fk_user_skills_skill` → `skills(skill_id)` — indexed (`idx_user_skills_skill_id`)
- `declared_level` `VARCHAR(30)` *(nullable — approved deviation; see below)* (`CHECK` enum: `BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`)
- `verified_level` `VARCHAR(30)` (nullable; same `ProficiencyLevel` enum)
- `verified` `BOOLEAN NOT NULL DEFAULT false` — indexed (`idx_user_skills_verified`)
- `confidence_score` `FLOAT4` (nullable; finite in `[0.0, 1.0]`)
- **Unique Constraint:** `uk_user_skills_user_skill (user_id, skill_id)`

### 3. `code_evidence` (`CodeEvidence`)
- `evidence_id` `UUID PRIMARY KEY` (`GenerationType.UUID`)
- `commit_id` `UUID NOT NULL` — external reference to Repository/GitHub domain — indexed (`idx_code_evidence_commit_id`)
- `skill_id` `UUID NOT NULL` — FK `fk_code_evidence_skill` → `skills(skill_id)` — indexed (`idx_code_evidence_skill_id`)
- `file_path` `VARCHAR(500) NOT NULL`
- `evidence_type` `VARCHAR(50) NOT NULL` (`CHECK` enum: `CODE_USAGE`, `IMPORT_REFERENCE`, `CLASS_IMPLEMENTATION`, `FUNCTION_IMPLEMENTATION`, `CONFIGURATION`, `DEPENDENCY_REFERENCE`, `OTHER`) — indexed (`idx_code_evidence_evidence_type`)
- `evidence_description` `TEXT`
- `confidence_score` `FLOAT4 NOT NULL` (finite in `[0.0, 1.0]`)
- `verified_at` `TIMESTAMP(6) NOT NULL`

### 4. `target_roles` (`TargetRole`)
- `role_id` `UUID PRIMARY KEY` (`GenerationType.UUID`)
- `role_name` `VARCHAR(150) NOT NULL UNIQUE`
- `description` `TEXT`

### 5. `role_skills` (`RoleSkill`)
- `role_skill_id` `UUID PRIMARY KEY` (`GenerationType.UUID`)
- `role_id` `UUID NOT NULL` — FK `fk_role_skills_target_role` → `target_roles(role_id)` — indexed (`idx_role_skills_role_id`)
- `skill_id` `UUID NOT NULL` — FK `fk_role_skills_skill` → `skills(skill_id)` — indexed (`idx_role_skills_skill_id`)
- `required_level` `VARCHAR(30) NOT NULL` (`ProficiencyLevel` enum)
- `mandatory` `BOOLEAN NOT NULL`
- **Unique Constraint:** `uk_role_skills_role_skill (role_id, skill_id)`

### 6. `processed_analyses` (`ProcessedAnalysis`) *(Approved Addition for Durable Idempotency)*
- `analysis_id` `UUID PRIMARY KEY` (assigned from AI request — idempotency key)
- `user_id` `UUID NOT NULL` — indexed (`idx_processed_analyses_user_id`)
- `repository_id` `UUID` (nullable)
- `commit_id` `UUID NOT NULL` — indexed (`idx_processed_analyses_commit_id`)
- `commit_hash` `VARCHAR(64) NOT NULL`
- `analysis_timestamp` `TIMESTAMP(6) NOT NULL`
- `processed_at` `TIMESTAMP(6) NOT NULL`
- `detected_skill_count` `INTEGER NOT NULL`
- `evidence_count` `INTEGER NOT NULL`

---

## ER Diagram Comparison & Approved Deviations

| Item | Status | Reason |
|---|---|---|
| `Skill`, `UserSkill`, `CodeEvidence`, `TargetRole`, `RoleSkill` | Exact match | Follows ER diagram; no separate `VerifiedSkill` entity; `userId` and `commitId` stored as external UUIDs |
| `processed_analyses` table | **Approved addition (Step 10)** | Provides durable, transactional idempotency for `analysisId` even when an analysis has zero or multiple evidence items |
| `user_skills.declared_level` nullable | **Approved change (Step 10)** | Prevents fabricating self-declarations when AI detects a skill the candidate never declared; candidate DTOs still require `@NotNull declaredLevel` |
| `code_evidence` lacks `user_id` | Matches ER (known limitation) | `GET /api/v1/users/{userId}/skills/{skillId}/evidence` validates `UserSkill` exists and returns historical evidence for `skillId`; strict per-user commit filtering awaits Repository/GitHub integration |
