package com.web.skillservice.service;

import com.web.skillservice.dto.CodeEvidenceRequest;
import com.web.skillservice.dto.CodeEvidenceResponse;
import com.web.skillservice.entity.CodeEvidence;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.enums.EvidenceType;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodeEvidenceServiceTests {

    @Mock
    private CodeEvidenceRepository codeEvidenceRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private UserSkillRepository userSkillRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private CodeEvidenceService codeEvidenceService;

    @BeforeEach
    void setUp() {
        codeEvidenceService = new CodeEvidenceService(
            codeEvidenceRepository,
            skillRepository,
            userSkillRepository,
            mapper
        );
    }

    private CodeEvidenceRequest validRequest(UUID commitId, UUID skillId, float score, LocalDateTime verifiedAt) {
        CodeEvidenceRequest request = new CodeEvidenceRequest();
        request.setCommitId(commitId);
        request.setSkillId(skillId);
        request.setFilePath("src/main/java/Service.java");
        request.setEvidenceType(EvidenceType.CLASS_IMPLEMENTATION);
        request.setEvidenceDescription("Implements service pattern");
        request.setConfidenceScore(score);
        request.setVerifiedAt(verifiedAt);
        return request;
    }

    @Test
    void recordCodeEvidenceAppendsMultipleHistoricalRecordsWithoutOverwriting() {
        UUID commitId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        Skill java = Skill.builder().skillId(skillId).skillName("Java").category(SkillCategory.PROGRAMMING_LANGUAGE).build();

        when(skillRepository.findById(skillId)).thenReturn(Optional.of(java));
        when(codeEvidenceRepository.save(any(CodeEvidence.class))).thenAnswer(invocation -> {
            CodeEvidence ev = invocation.getArgument(0);
            ev.setEvidenceId(UUID.randomUUID());
            return ev;
        });

        CodeEvidenceResponse first = codeEvidenceService.recordCodeEvidence(
            validRequest(commitId, skillId, 0.80f, LocalDateTime.now().minusMinutes(10))
        );
        CodeEvidenceResponse second = codeEvidenceService.recordCodeEvidence(
            validRequest(commitId, skillId, 0.95f, LocalDateTime.now())
        );

        assertNotEquals(first.getEvidenceId(), second.getEvidenceId());
        assertEquals(0.80f, first.getConfidenceScore());
        assertEquals(0.95f, second.getConfidenceScore());
        assertEquals("Java", first.getSkillName());
        verify(codeEvidenceRepository, times(2)).save(any(CodeEvidence.class));
    }

    @Test
    void recordCodeEvidenceRejectsInvalidConfidenceScoresAndMissingSkill() {
        UUID commitId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();

        assertThrows(InvalidRequestException.class, () ->
            codeEvidenceService.recordCodeEvidence(validRequest(commitId, skillId, -0.1f, LocalDateTime.now())));
        assertThrows(InvalidRequestException.class, () ->
            codeEvidenceService.recordCodeEvidence(validRequest(commitId, skillId, 1.1f, LocalDateTime.now())));
        assertThrows(InvalidRequestException.class, () ->
            codeEvidenceService.recordCodeEvidence(validRequest(commitId, skillId, Float.NaN, LocalDateTime.now())));
        assertThrows(InvalidRequestException.class, () ->
            codeEvidenceService.recordCodeEvidence(validRequest(commitId, skillId, Float.POSITIVE_INFINITY, LocalDateTime.now())));
        verifyNoInteractions(codeEvidenceRepository);

        when(skillRepository.findById(skillId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () ->
            codeEvidenceService.recordCodeEvidence(validRequest(commitId, skillId, 0.8f, LocalDateTime.now())));
        verify(codeEvidenceRepository, never()).save(any());
    }

    @Test
    void retrievalMethodsWorkAndHandleMissingRecords() {
        UUID evidenceId = UUID.randomUUID();
        UUID commitId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        Skill java = Skill.builder().skillId(skillId).skillName("Java").build();

        CodeEvidence evidence = CodeEvidence.builder()
            .evidenceId(evidenceId)
            .commitId(commitId)
            .skill(java)
            .filePath("src/App.java")
            .evidenceType(EvidenceType.CODE_USAGE)
            .confidenceScore(0.9f)
            .verifiedAt(LocalDateTime.now())
            .build();

        when(codeEvidenceRepository.findById(evidenceId)).thenReturn(Optional.of(evidence));
        assertEquals(evidenceId, codeEvidenceService.getEvidenceById(evidenceId).getEvidenceId());

        UUID missingEvidence = UUID.randomUUID();
        when(codeEvidenceRepository.findById(missingEvidence)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> codeEvidenceService.getEvidenceById(missingEvidence));

        when(userSkillRepository.existsByUserIdAndSkillSkillId(userId, skillId)).thenReturn(true);
        when(codeEvidenceRepository.findBySkillSkillIdOrderByVerifiedAtDesc(skillId)).thenReturn(List.of(evidence));
        assertEquals(1, codeEvidenceService.getEvidenceForUserSkill(userId, skillId).size());

        UUID missingUser = UUID.randomUUID();
        when(userSkillRepository.existsByUserIdAndSkillSkillId(missingUser, skillId)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> codeEvidenceService.getEvidenceForUserSkill(missingUser, skillId));

        when(codeEvidenceRepository.findByCommitIdOrderByVerifiedAtDesc(commitId)).thenReturn(List.of(evidence));
        assertEquals(1, codeEvidenceService.getEvidenceByCommitId(commitId).size());
    }
}
