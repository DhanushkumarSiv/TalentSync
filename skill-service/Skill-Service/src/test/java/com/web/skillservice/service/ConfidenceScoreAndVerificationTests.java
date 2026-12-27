package com.web.skillservice.service;

import com.web.skillservice.dto.AnalysisEvidenceDto;
import com.web.skillservice.dto.DetectedSkillDto;
import com.web.skillservice.dto.SkillAnalysisResultRequest;
import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.ProcessedAnalysisRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:confidence_policy_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false"
})
class ConfidenceScoreAndVerificationTests {

    @Autowired
    private ProcessedAnalysisRepository processedAnalysisRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private UserSkillRepository userSkillRepository;

    @Autowired
    private CodeEvidenceRepository codeEvidenceRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private SkillAnalysisService analysisService;

    @BeforeEach
    void setUp() {
        analysisService = new SkillAnalysisService(
            processedAnalysisRepository,
            skillRepository,
            userSkillRepository,
            codeEvidenceRepository,
            mapper
        );
    }

    @ParameterizedTest
    @ValueSource(floats = {0.0f, 0.5f, 1.0f})
    void validBoundaryConfidenceScoresAreAccepted(float score) {
        assertDoesNotThrow(() -> ConfidenceScoreValidator.validate(score));
    }

    @ParameterizedTest
    @ValueSource(floats = {-0.001f, -1.0f, 1.001f, 2.0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY})
    void invalidConfidenceScoresAreRejected(float score) {
        assertThrows(InvalidRequestException.class, () -> ConfidenceScoreValidator.validate(score));
    }

    @Test
    void nullConfidenceScoreIsRejected() {
        assertThrows(InvalidRequestException.class, () -> ConfidenceScoreValidator.validate(null));
    }

    @Test
    void repeatedAnalysisAndProficiencyConfidenceIndependenceWork() {
        Skill java = skillRepository.saveAndFlush(Skill.builder()
            .skillName("Java")
            .category(SkillCategory.PROGRAMMING_LANGUAGE)
            .build());
        Skill kotlin = skillRepository.saveAndFlush(Skill.builder()
            .skillName("Kotlin")
            .category(SkillCategory.PROGRAMMING_LANGUAGE)
            .build());

        UUID userId = UUID.randomUUID();
        userSkillRepository.saveAndFlush(UserSkill.builder()
            .userId(userId)
            .skill(java)
            .declaredLevel(ProficiencyLevel.BEGINNER)
            .verified(false)
            .build());

        // Analysis 1:
        // - Existing Java: BEGINNER declared, AI detects EXPERT at 1.0 -> verified=true, declaredLevel stays BEGINNER
        // - New Kotlin: AI detects EXPERT at 0.5 -> verified=false (proficiency independent of confidence), declaredLevel=null
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 27, 10, 0, 0);
        SkillAnalysisResultRequest req1 = request(
            UUID.randomUUID(), userId, UUID.randomUUID(), "hash1", t1,
            List.of(
                detected(java.getSkillId(), ProficiencyLevel.EXPERT, 1.0f),
                detected(kotlin.getSkillId(), ProficiencyLevel.EXPERT, 0.5f)
            ),
            List.of(
                evidence(java.getSkillId(), "src/A.java", 1.0f, t1),
                evidence(java.getSkillId(), "src/B.java", 0.0f, t1.plusSeconds(1))
            )
        );
        analysisService.ingestAnalysisResult(req1);

        UserSkill java1 = userSkillRepository.findByUserIdAndSkillSkillId(userId, java.getSkillId()).orElseThrow();
        assertEquals(ProficiencyLevel.BEGINNER, java1.getDeclaredLevel());
        assertEquals(ProficiencyLevel.EXPERT, java1.getVerifiedLevel());
        assertEquals(1.0f, java1.getConfidenceScore());
        assertTrue(java1.isVerified());

        UserSkill kotlin1 = userSkillRepository.findByUserIdAndSkillSkillId(userId, kotlin.getSkillId()).orElseThrow();
        assertNull(kotlin1.getDeclaredLevel());
        assertEquals(ProficiencyLevel.EXPERT, kotlin1.getVerifiedLevel());
        assertEquals(0.5f, kotlin1.getConfidenceScore());
        assertFalse(kotlin1.isVerified());

        // Analysis 2 (repeated): updates current snapshot, preserves declaredLevel, retains all prior evidence,
        // and does not silently revoke previously verified Java when a lower-confidence analysis arrives.
        LocalDateTime t2 = t1.plusHours(1);
        SkillAnalysisResultRequest req2 = request(
            UUID.randomUUID(), userId, UUID.randomUUID(), "hash2", t2,
            List.of(
                detected(java.getSkillId(), ProficiencyLevel.INTERMEDIATE, 0.5f),
                detected(kotlin.getSkillId(), ProficiencyLevel.BEGINNER, 1.0f)
            ),
            List.of(
                evidence(java.getSkillId(), "src/C.java", 0.5f, t2)
            )
        );
        analysisService.ingestAnalysisResult(req2);

        UserSkill java2 = userSkillRepository.findByUserIdAndSkillSkillId(userId, java.getSkillId()).orElseThrow();
        assertEquals(ProficiencyLevel.BEGINNER, java2.getDeclaredLevel());
        assertEquals(ProficiencyLevel.INTERMEDIATE, java2.getVerifiedLevel());
        assertEquals(0.5f, java2.getConfidenceScore());
        assertTrue(java2.isVerified());

        // New AI-detected Kotlin now verifies at BEGINNER with confidence 1.0
        UserSkill kotlin2 = userSkillRepository.findByUserIdAndSkillSkillId(userId, kotlin.getSkillId()).orElseThrow();
        assertNull(kotlin2.getDeclaredLevel());
        assertEquals(ProficiencyLevel.BEGINNER, kotlin2.getVerifiedLevel());
        assertEquals(1.0f, kotlin2.getConfidenceScore());
        assertTrue(kotlin2.isVerified());

        // Multiple historical evidence records for Java are preserved (2 from req1 + 1 from req2)
        List<CodeEvidence> javaHistory = codeEvidenceRepository.findBySkillSkillIdOrderByVerifiedAtDesc(java.getSkillId());
        assertEquals(3, javaHistory.size());
        assertEquals(0.5f, javaHistory.get(0).getConfidenceScore());
        assertEquals(0.0f, javaHistory.get(1).getConfidenceScore());
        assertEquals(1.0f, javaHistory.get(2).getConfidenceScore());
    }

    private DetectedSkillDto detected(UUID skillId, ProficiencyLevel level, float score) {
        DetectedSkillDto dto = new DetectedSkillDto();
        dto.setSkillId(skillId);
        dto.setDetectedLevel(level);
        dto.setConfidenceScore(score);
        return dto;
    }

    private AnalysisEvidenceDto evidence(UUID skillId, String filePath, float score, LocalDateTime verifiedAt) {
        AnalysisEvidenceDto dto = new AnalysisEvidenceDto();
        dto.setSkillId(skillId);
        dto.setFilePath(filePath);
        dto.setEvidenceType(EvidenceType.CODE_USAGE);
        dto.setEvidenceDescription("Evidence in " + filePath);
        dto.setConfidenceScore(score);
        dto.setVerifiedAt(verifiedAt);
        return dto;
    }

    private SkillAnalysisResultRequest request(
        UUID analysisId,
        UUID userId,
        UUID commitId,
        String commitHash,
        LocalDateTime timestamp,
        List<DetectedSkillDto> skills,
        List<AnalysisEvidenceDto> evidence
    ) {
        SkillAnalysisResultRequest req = new SkillAnalysisResultRequest();
        req.setAnalysisId(analysisId);
        req.setUserId(userId);
        req.setCommitId(commitId);
        req.setCommitHash(commitHash);
        req.setAnalysisTimestamp(timestamp);
        req.setDetectedSkills(skills);
        req.setEvidence(evidence);
        return req;
    }
}
