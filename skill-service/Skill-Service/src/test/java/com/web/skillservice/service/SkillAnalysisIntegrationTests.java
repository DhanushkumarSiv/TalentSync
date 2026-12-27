package com.web.skillservice.service;

import com.web.skillservice.dto.AnalysisEvidenceDto;
import com.web.skillservice.dto.DetectedSkillDto;
import com.web.skillservice.dto.SkillAnalysisResultRequest;
import com.web.skillservice.dto.SkillAnalysisResultResponse;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.ProcessedAnalysisRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:skill_analysis_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false"
})
class SkillAnalysisIntegrationTests {

    @Autowired
    private ProcessedAnalysisRepository processedAnalysisRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private UserSkillRepository userSkillRepository;

    @Autowired
    private CodeEvidenceRepository codeEvidenceRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private SkillAnalysisService service;

    @BeforeEach
    void setUp() {
        service = new SkillAnalysisService(
            processedAnalysisRepository,
            skillRepository,
            userSkillRepository,
            codeEvidenceRepository,
            mapper
        );
    }

    @Test
    void ingestionPersistsAtomicallyEnforcesDurableIdempotencyAndPreservesHistory() {
        Skill java = skillRepository.saveAndFlush(Skill.builder()
            .skillName("Java")
            .category(SkillCategory.PROGRAMMING_LANGUAGE)
            .build());
        Skill docker = skillRepository.saveAndFlush(Skill.builder()
            .skillName("Docker")
            .category(SkillCategory.TOOL)
            .build());

        UUID userId = UUID.randomUUID();
        UUID commit1 = UUID.randomUUID();
        UUID commit2 = UUID.randomUUID();
        UUID analysis1 = UUID.randomUUID();
        UUID analysis2 = UUID.randomUUID();

        // Pre-declared Java skill
        userSkillRepository.saveAndFlush(UserSkill.builder()
            .userId(userId)
            .skill(java)
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .verified(false)
            .build());

        SkillAnalysisResultRequest req1 = buildRequest(analysis1, userId, commit1, "hash1", java, docker, 0.85f);
        SkillAnalysisResultResponse resp1 = service.ingestAnalysisResult(req1);

        assertEquals(2, resp1.getUpdatedSkillsCount());
        assertEquals(1, codeEvidenceRepository.findBySkillSkillId(java.getSkillId()).size());
        assertTrue(processedAnalysisRepository.existsById(analysis1));

        UserSkill javaAfter = userSkillRepository.findByUserIdAndSkillSkillId(userId, java.getSkillId()).orElseThrow();
        assertEquals(ProficiencyLevel.INTERMEDIATE, javaAfter.getDeclaredLevel());
        assertEquals(ProficiencyLevel.ADVANCED, javaAfter.getVerifiedLevel());
        assertTrue(javaAfter.isVerified());

        UserSkill dockerAfter = userSkillRepository.findByUserIdAndSkillSkillId(userId, docker.getSkillId()).orElseThrow();
        assertNull(dockerAfter.getDeclaredLevel());
        assertTrue(dockerAfter.isVerified());

        // Replaying the same analysisId is rejected durably and does not duplicate evidence
        assertThrows(ResourceConflictException.class, () -> service.ingestAnalysisResult(req1));
        assertEquals(1, codeEvidenceRepository.findBySkillSkillId(java.getSkillId()).size());

        // New analysis appends historical evidence without overwriting prior records
        SkillAnalysisResultRequest req2 = buildRequest(analysis2, userId, commit2, "hash2", java, docker, 0.94f);
        service.ingestAnalysisResult(req2);
        assertEquals(2, codeEvidenceRepository.findBySkillSkillId(java.getSkillId()).size());
        assertEquals(2, processedAnalysisRepository.count());
    }

    private SkillAnalysisResultRequest buildRequest(
        UUID analysisId,
        UUID userId,
        UUID commitId,
        String commitHash,
        Skill java,
        Skill docker,
        float confidence
    ) {
        DetectedSkillDto dJava = new DetectedSkillDto();
        dJava.setSkillId(java.getSkillId());
        dJava.setDetectedLevel(ProficiencyLevel.ADVANCED);
        dJava.setConfidenceScore(confidence);

        DetectedSkillDto dDocker = new DetectedSkillDto();
        dDocker.setSkillName(docker.getSkillName());
        dDocker.setDetectedLevel(ProficiencyLevel.INTERMEDIATE);
        dDocker.setConfidenceScore(0.75f);

        AnalysisEvidenceDto ev = new AnalysisEvidenceDto();
        ev.setSkillId(java.getSkillId());
        ev.setFilePath("src/Main.java");
        ev.setEvidenceType(EvidenceType.CLASS_IMPLEMENTATION);
        ev.setEvidenceDescription("Java implementation");
        ev.setConfidenceScore(confidence);
        ev.setVerifiedAt(LocalDateTime.now());

        SkillAnalysisResultRequest req = new SkillAnalysisResultRequest();
        req.setAnalysisId(analysisId);
        req.setUserId(userId);
        req.setCommitId(commitId);
        req.setCommitHash(commitHash);
        req.setAnalysisTimestamp(LocalDateTime.now());
        req.setDetectedSkills(List.of(dJava, dDocker));
        req.setEvidence(List.of(ev));
        return req;
    }
}
