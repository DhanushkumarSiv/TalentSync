package com.web.skillservice.service;

import com.web.skillservice.dto.AnalysisEvidenceDto;
import com.web.skillservice.dto.DetectedSkillDto;
import com.web.skillservice.dto.SkillAnalysisResultRequest;
import com.web.skillservice.dto.SkillAnalysisResultResponse;
import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.ProcessedAnalysis;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.ProcessedAnalysisRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SkillAnalysisServiceTests {

    @Mock
    private ProcessedAnalysisRepository processedAnalysisRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private UserSkillRepository userSkillRepository;

    @Mock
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

    private SkillAnalysisResultRequest baseRequest(UUID analysisId, UUID userId, UUID commitId) {
        SkillAnalysisResultRequest req = new SkillAnalysisResultRequest();
        req.setAnalysisId(analysisId);
        req.setUserId(userId);
        req.setRepositoryId(UUID.randomUUID());
        req.setCommitId(commitId);
        req.setCommitHash("abc123def456");
        req.setAnalysisTimestamp(LocalDateTime.now());
        req.setDetectedSkills(List.of());
        req.setEvidence(List.of());
        return req;
    }

    @Test
    void ingestUpdatesExistingPreservesDeclaredCreatesAiOnlyAppliesThresholdAndAppendsEvidence() {
        UUID analysisId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID commitId = UUID.randomUUID();
        UUID javaId = UUID.randomUUID();
        UUID dockerId = UUID.randomUUID();
        UUID lowSkillId = UUID.randomUUID();

        Skill java = Skill.builder().skillId(javaId).skillName("Java").category(SkillCategory.PROGRAMMING_LANGUAGE).build();
        Skill docker = Skill.builder().skillId(dockerId).skillName("Docker").category(SkillCategory.TOOL).build();
        Skill lowSkill = Skill.builder().skillId(lowSkillId).skillName("Bash").category(SkillCategory.TOOL).build();

        UserSkill existingJava = UserSkill.builder()
            .userSkillId(UUID.randomUUID())
            .userId(userId)
            .skill(java)
            .declaredLevel(ProficiencyLevel.BEGINNER)
            .verified(false)
            .build();

        DetectedSkillDto dJava = new DetectedSkillDto();
        dJava.setSkillId(javaId);
        dJava.setDetectedLevel(ProficiencyLevel.ADVANCED);
        dJava.setConfidenceScore(0.90f);

        DetectedSkillDto dDocker = new DetectedSkillDto();
        dDocker.setSkillName("Docker");
        dDocker.setDetectedLevel(ProficiencyLevel.INTERMEDIATE);
        dDocker.setConfidenceScore(0.60f);

        DetectedSkillDto dLow = new DetectedSkillDto();
        dLow.setSkillId(lowSkillId);
        dLow.setDetectedLevel(ProficiencyLevel.BEGINNER);
        dLow.setConfidenceScore(0.45f);

        AnalysisEvidenceDto ev = new AnalysisEvidenceDto();
        ev.setSkillName("Java");
        ev.setFilePath("src/App.java");
        ev.setEvidenceType(EvidenceType.CLASS_IMPLEMENTATION);
        ev.setEvidenceDescription("Spring Boot service");
        ev.setConfidenceScore(0.90f);
        ev.setVerifiedAt(LocalDateTime.now());

        SkillAnalysisResultRequest request = baseRequest(analysisId, userId, commitId);
        request.setDetectedSkills(List.of(dJava, dDocker, dLow));
        request.setEvidence(List.of(ev));

        when(processedAnalysisRepository.existsById(analysisId)).thenReturn(false);
        when(skillRepository.findById(javaId)).thenReturn(Optional.of(java));
        when(skillRepository.findBySkillNameIgnoreCase("Docker")).thenReturn(Optional.of(docker));
        when(skillRepository.findById(lowSkillId)).thenReturn(Optional.of(lowSkill));
        when(skillRepository.findBySkillNameIgnoreCase("Java")).thenReturn(Optional.of(java));

        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, javaId)).thenReturn(Optional.of(existingJava));
        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, dockerId)).thenReturn(Optional.empty());
        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, lowSkillId)).thenReturn(Optional.empty());
        when(userSkillRepository.save(any(UserSkill.class))).thenAnswer(inv -> inv.getArgument(0));
        when(codeEvidenceRepository.save(any(CodeEvidence.class))).thenAnswer(inv -> inv.getArgument(0));
        when(processedAnalysisRepository.saveAndFlush(any(ProcessedAnalysis.class))).thenAnswer(inv -> inv.getArgument(0));

        SkillAnalysisResultResponse response = service.ingestAnalysisResult(request);

        assertEquals(analysisId, response.getAnalysisId());
        assertEquals(3, response.getUpdatedSkillsCount());
        assertEquals(2, response.getVerifiedSkillsCount());
        assertEquals(1, response.getEvidenceRecordsCreated());

        // Existing Java preserves declaredLevel=BEGINNER and becomes verified
        assertEquals(ProficiencyLevel.BEGINNER, response.getUpdatedSkills().get(0).getDeclaredLevel());
        assertEquals(ProficiencyLevel.ADVANCED, response.getUpdatedSkills().get(0).getVerifiedLevel());
        assertTrue(response.getUpdatedSkills().get(0).isVerified());

        // AI-only Docker has declaredLevel=null and verified=true (confidence == threshold 0.60)
        assertNull(response.getUpdatedSkills().get(1).getDeclaredLevel());
        assertTrue(response.getUpdatedSkills().get(1).isVerified());

        // Below-threshold Bash has declaredLevel=null and verified=false
        assertNull(response.getUpdatedSkills().get(2).getDeclaredLevel());
        assertFalse(response.getUpdatedSkills().get(2).isVerified());
        assertEquals(ProficiencyLevel.BEGINNER, response.getUpdatedSkills().get(2).getVerifiedLevel());

        ArgumentCaptor<ProcessedAnalysis> paCaptor = ArgumentCaptor.forClass(ProcessedAnalysis.class);
        verify(processedAnalysisRepository).saveAndFlush(paCaptor.capture());
        assertEquals(3, paCaptor.getValue().getDetectedSkillCount());
        assertEquals(1, paCaptor.getValue().getEvidenceCount());
        verify(codeEvidenceRepository, times(1)).save(any(CodeEvidence.class));
        verify(skillRepository, never()).save(any());
    }

    @Test
    void ingestRejectsDuplicateAnalysisIdWithoutMutations() {
        UUID analysisId = UUID.randomUUID();
        SkillAnalysisResultRequest request = baseRequest(analysisId, UUID.randomUUID(), UUID.randomUUID());
        when(processedAnalysisRepository.existsById(analysisId)).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> service.ingestAnalysisResult(request));
        verifyNoInteractions(skillRepository, userSkillRepository, codeEvidenceRepository);
    }

    @Test
    void ingestRejectsUnknownSkillMissingReferenceMismatchAndInvalidConfidence() {
        UUID analysisId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID commitId = UUID.randomUUID();
        when(processedAnalysisRepository.existsById(analysisId)).thenReturn(false);

        DetectedSkillDto unknown = new DetectedSkillDto();
        unknown.setSkillName("NonExistentSkill");
        unknown.setDetectedLevel(ProficiencyLevel.ADVANCED);
        unknown.setConfidenceScore(0.9f);
        SkillAnalysisResultRequest unknownReq = baseRequest(analysisId, userId, commitId);
        unknownReq.setDetectedSkills(List.of(unknown));
        when(skillRepository.findBySkillNameIgnoreCase("NonExistentSkill")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.ingestAnalysisResult(unknownReq));
        verifyNoInteractions(userSkillRepository, codeEvidenceRepository);

        DetectedSkillDto missingRef = new DetectedSkillDto();
        missingRef.setDetectedLevel(ProficiencyLevel.BEGINNER);
        missingRef.setConfidenceScore(0.5f);
        SkillAnalysisResultRequest missingReq = baseRequest(analysisId, userId, commitId);
        missingReq.setDetectedSkills(List.of(missingRef));
        assertThrows(InvalidRequestException.class, () -> service.ingestAnalysisResult(missingReq));

        UUID javaId = UUID.randomUUID();
        DetectedSkillDto mismatch = new DetectedSkillDto();
        mismatch.setSkillId(javaId);
        mismatch.setSkillName("Python");
        mismatch.setDetectedLevel(ProficiencyLevel.BEGINNER);
        mismatch.setConfidenceScore(0.7f);
        SkillAnalysisResultRequest mismatchReq = baseRequest(analysisId, userId, commitId);
        mismatchReq.setDetectedSkills(List.of(mismatch));
        when(skillRepository.findById(javaId)).thenReturn(Optional.of(Skill.builder().skillId(javaId).skillName("Java").build()));
        assertThrows(InvalidRequestException.class, () -> service.ingestAnalysisResult(mismatchReq));

        DetectedSkillDto nanScore = new DetectedSkillDto();
        nanScore.setSkillName("Java");
        nanScore.setDetectedLevel(ProficiencyLevel.BEGINNER);
        nanScore.setConfidenceScore(Float.NaN);
        SkillAnalysisResultRequest nanReq = baseRequest(analysisId, userId, commitId);
        nanReq.setDetectedSkills(List.of(nanScore));
        assertThrows(InvalidRequestException.class, () -> service.ingestAnalysisResult(nanReq));
    }
}
