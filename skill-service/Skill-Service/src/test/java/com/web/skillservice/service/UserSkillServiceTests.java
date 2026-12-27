package com.web.skillservice.service;

import com.web.skillservice.dto.AddUserSkillRequest;
import com.web.skillservice.dto.UpdateUserSkillRequest;
import com.web.skillservice.dto.UserSkillResponse;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.UserSkill;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSkillServiceTests {

    @Mock
    private UserSkillRepository userSkillRepository;

    @Mock
    private SkillRepository skillRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private UserSkillService userSkillService;

    @BeforeEach
    void setUp() {
        userSkillService = new UserSkillService(userSkillRepository, skillRepository, mapper);
    }

    private Skill skill(UUID skillId, String name) {
        return Skill.builder()
            .skillId(skillId)
            .skillName(name)
            .category(SkillCategory.PROGRAMMING_LANGUAGE)
            .build();
    }

    @Test
    void addUserSkillValidatesSkillAndForcesUnverifiedInitialState() {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        Skill java = skill(skillId, "Java");

        AddUserSkillRequest request = new AddUserSkillRequest();
        request.setUserId(userId);
        request.setSkillId(skillId);
        request.setDeclaredLevel(ProficiencyLevel.INTERMEDIATE);

        when(skillRepository.findById(skillId)).thenReturn(Optional.of(java));
        when(userSkillRepository.existsByUserIdAndSkillSkillId(userId, skillId)).thenReturn(false);
        when(userSkillRepository.save(any(UserSkill.class))).thenAnswer(invocation -> {
            UserSkill us = invocation.getArgument(0);
            us.setUserSkillId(UUID.randomUUID());
            return us;
        });

        UserSkillResponse response = userSkillService.addUserSkill(userId, request);

        ArgumentCaptor<UserSkill> captor = ArgumentCaptor.forClass(UserSkill.class);
        verify(userSkillRepository).save(captor.capture());
        UserSkill saved = captor.getValue();

        assertEquals(userId, saved.getUserId());
        assertEquals(skillId, saved.getSkill().getSkillId());
        assertEquals(ProficiencyLevel.INTERMEDIATE, saved.getDeclaredLevel());
        assertFalse(saved.isVerified());
        assertNull(saved.getVerifiedLevel());
        assertNull(saved.getConfidenceScore());

        assertEquals("Java", response.getSkillName());
        assertFalse(response.isVerified());
        assertNull(response.getVerifiedLevel());
        assertNull(response.getConfidenceScore());
    }

    @Test
    void addUserSkillRejectsMismatchedPathAndBodyUserId() {
        AddUserSkillRequest request = new AddUserSkillRequest();
        request.setUserId(UUID.randomUUID());
        request.setSkillId(UUID.randomUUID());
        request.setDeclaredLevel(ProficiencyLevel.BEGINNER);

        assertThrows(InvalidRequestException.class, () -> userSkillService.addUserSkill(UUID.randomUUID(), request));
        verifyNoInteractions(skillRepository, userSkillRepository);
    }

    @Test
    void addUserSkillRejectsMissingSkillAndDuplicates() {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        AddUserSkillRequest request = new AddUserSkillRequest();
        request.setUserId(userId);
        request.setSkillId(skillId);
        request.setDeclaredLevel(ProficiencyLevel.ADVANCED);

        when(skillRepository.findById(skillId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> userSkillService.addUserSkill(userId, request));
        verify(userSkillRepository, never()).save(any());

        when(skillRepository.findById(skillId)).thenReturn(Optional.of(skill(skillId, "Java")));
        when(userSkillRepository.existsByUserIdAndSkillSkillId(userId, skillId)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> userSkillService.addUserSkill(userId, request));
        verify(userSkillRepository, never()).save(any());
    }

    @Test
    void getUserSkillsAndGetSingleSkillWork() {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        UserSkill record = UserSkill.builder()
            .userSkillId(UUID.randomUUID())
            .userId(userId)
            .skill(skill(skillId, "Java"))
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .build();

        when(userSkillRepository.findByUserId(userId)).thenReturn(List.of(record));
        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, skillId)).thenReturn(Optional.of(record));

        assertEquals(1, userSkillService.getUserSkills(userId).size());
        assertEquals(skillId, userSkillService.getUserSkill(userId, skillId).getSkillId());

        UUID missingSkill = UUID.randomUUID();
        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, missingSkill)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> userSkillService.getUserSkill(userId, missingSkill));
    }

    @Test
    void updateDeclaredLevelPreservesAiVerifiedFields() {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        UserSkill existing = UserSkill.builder()
            .userSkillId(UUID.randomUUID())
            .userId(userId)
            .skill(skill(skillId, "Java"))
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .verified(true)
            .verifiedLevel(ProficiencyLevel.ADVANCED)
            .confidenceScore(0.92f)
            .build();

        UpdateUserSkillRequest request = new UpdateUserSkillRequest();
        request.setDeclaredLevel(ProficiencyLevel.EXPERT);

        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, skillId)).thenReturn(Optional.of(existing));
        when(userSkillRepository.save(any(UserSkill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserSkillResponse response = userSkillService.updateDeclaredLevel(userId, skillId, request);

        assertEquals(ProficiencyLevel.EXPERT, response.getDeclaredLevel());
        assertTrue(response.isVerified());
        assertEquals(ProficiencyLevel.ADVANCED, response.getVerifiedLevel());
        assertEquals(0.92f, response.getConfidenceScore());
    }

    @Test
    void deleteUserSkillDeletesOnlyAssignmentAndNeverMasterSkill() {
        UUID userId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        UserSkill existing = UserSkill.builder()
            .userSkillId(UUID.randomUUID())
            .userId(userId)
            .skill(skill(skillId, "Java"))
            .declaredLevel(ProficiencyLevel.INTERMEDIATE)
            .build();

        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, skillId)).thenReturn(Optional.of(existing));

        userSkillService.deleteUserSkill(userId, skillId);

        verify(userSkillRepository).delete(existing);
        verifyNoInteractions(skillRepository);

        UUID missingSkill = UUID.randomUUID();
        when(userSkillRepository.findByUserIdAndSkillSkillId(userId, missingSkill)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> userSkillService.deleteUserSkill(userId, missingSkill));
    }
}
