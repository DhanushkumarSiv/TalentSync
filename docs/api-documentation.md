# TalentSync — API Documentation (Skill Service)

- **Service:** `skill-service/Skill-Service`
- **Default Base URL:** `http://localhost:8083` (configurable via `SERVER_PORT`)
- **Content-Type:** `application/json`
- **Security Note:** Authentication and authorization are intentionally deferred in Phase 2.
  - Candidate path `userId` parameters must **not** be trusted as production identities.
  - `/api/v1/internal/**` endpoints are development-only and **must** require service-to-service authentication before deployment.

---

## 1. Health Check

| Method | Path | Success | Failure |
|---|---|---|---|
| `GET` | `/api/v1/health` | `200 OK` (`status: "UP"`, `database: "UP"`) | `503 Service Unavailable` (`status: "DOWN"`, `database: "DOWN"`) |

---

## 2. Skill Catalogue (`/api/v1/skills`)

| Method | Path | Description | Success Status |
|---|---|---|---|
| `POST` | `/api/v1/skills` | Create a skill (unique `skillName`, case-insensitive) | `201 Created` (`Location`) |
| `GET` | `/api/v1/skills` | List all skills | `200 OK` |
| `GET` | `/api/v1/skills/{skillId}` | Get skill by UUID | `200 OK` |
| `GET` | `/api/v1/skills/search?name={name}` | Case-insensitive substring search by name | `200 OK` |
| `GET` | `/api/v1/skills/category/{category}` | Filter by `SkillCategory` enum | `200 OK` |
| `PUT` | `/api/v1/skills/{skillId}` | Partially update `skillName`, `category`, `description` | `200 OK` |
| `DELETE` | `/api/v1/skills/{skillId}` | Delete skill if unreferenced by `UserSkill`, `CodeEvidence`, `RoleSkill` | `204 No Content` |

---

## 3. Candidate Self-Declared Skills (`/api/v1/users/{userId}/skills`)

Candidate DTOs strictly exclude `verified`, `verifiedLevel`, `confidenceScore`, and AI evidence fields.

| Method | Path | Description | Success Status |
|---|---|---|---|
| `POST` | `/api/v1/users/{userId}/skills` | Declare a skill (`verified=false`, `verifiedLevel=null`, `confidenceScore=null`) | `201 Created` (`Location`) |
| `GET` | `/api/v1/users/{userId}/skills` | List all skills for candidate | `200 OK` |
| `GET` | `/api/v1/users/{userId}/skills/{skillId}` | Get single user-skill record | `200 OK` |
| `PUT` | `/api/v1/users/{userId}/skills/{skillId}` | Update `declaredLevel` only (preserves AI-verified fields) | `200 OK` |
| `DELETE` | `/api/v1/users/{userId}/skills/{skillId}` | Delete assignment only (never deletes master `Skill`) | `204 No Content` |

---

## 4. Target Roles & Role Skills

| Method | Path | Description | Success Status |
|---|---|---|---|
| `POST` | `/api/v1/target-roles` | Create target role (unique `roleName`) | `201 Created` (`Location`) |
| `GET` | `/api/v1/target-roles` | List all target roles | `200 OK` |
| `GET` | `/api/v1/target-roles/{roleId}` | Get target role by UUID | `200 OK` |
| `PUT` | `/api/v1/target-roles/{roleId}` | Partially update `roleName`, `description` | `200 OK` |
| `DELETE` | `/api/v1/target-roles/{roleId}` | Delete role if unreferenced by `RoleSkill` mappings | `204 No Content` |
| `POST` | `/api/v1/target-roles/{roleId}/skills` | Map existing `Skill` to `TargetRole` (`requiredLevel`, `mandatory`) | `201 Created` (`Location`) |
| `GET` | `/api/v1/target-roles/{roleId}/skills` | List all skill mappings for a target role | `200 OK` |
| `PUT` | `/api/v1/target-roles/{roleId}/skills/{skillId}` | Update `requiredLevel` and/or `mandatory` | `200 OK` |
| `DELETE` | `/api/v1/target-roles/{roleId}/skills/{skillId}` | Delete mapping only | `204 No Content` |

---

## 5. Code Evidence Retrieval

| Method | Path | Access Scope | Description |
|---|---|---|---|
| `GET` | `/api/v1/internal/code-evidence/{evidenceId}` | Internal (dev only) | Get single `CodeEvidence` record by UUID |
| `GET` | `/api/v1/users/{userId}/skills/{skillId}/evidence` | Candidate | Validates `UserSkill` exists; returns historical evidence for `skillId` ordered newest-first *(see ER boundary note in `database-design.md`)* |
| `GET` | `/api/v1/internal/commits/{commitId}/evidence` | Internal (dev only) | List evidence records for `commitId` ordered newest-first |

---

## 6. AI Analysis Result Ingestion (Internal)

- **`POST /api/v1/internal/skill-analysis-results`** → `201 Created` (`SkillAnalysisResultResponse`)
  - Request: `analysisId`, `userId`, optional `repositoryId`, `commitId`, `commitHash`, `analysisTimestamp`, `detectedSkills[]` (`skillId` or `skillName`, `detectedLevel`, `confidenceScore`), `evidence[]` (`skillId` or `skillName`, `filePath`, `evidenceType`, `evidenceDescription`, `confidenceScore`, `verifiedAt`).
  - Idempotent on `analysisId` (`409 Conflict` if already processed).
  - Resolves all skills against existing catalogue (`404` if unknown; never creates skills).
  - Preserves existing `declaredLevel` (sets `declaredLevel=null` on AI-only `UserSkill` creations).
  - Sets `verified=true` when `confidenceScore >= skill.verification.min-confidence-score` (default `0.6`).
  - Appends `CodeEvidence` records transactionally without overwriting prior evidence.

---

## 7. Standard Error Response (`ErrorResponseDto`)

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Confidence score must be a finite number between 0.0 and 1.0.",
  "timestamp": "2026-12-27T11:00:00.123456",
  "path": "/api/v1/internal/skill-analysis-results"
}
```

| Condition | HTTP Status |
|---|---|
| Bean Validation / invalid UUID / invalid enum / invalid confidence score / blank search / path-body mismatch / malformed JSON | `400 Bad Request` |
| Missing `Skill`, `UserSkill`, `TargetRole`, `RoleSkill`, or `CodeEvidence` | `404 Not Found` |
| Duplicate skill name, role name, user-skill, role-skill, `analysisId`, or referenced deletion | `409 Conflict` |
| Unexpected server error (logged server-side; generic safe message) | `500 Internal Server Error` |
