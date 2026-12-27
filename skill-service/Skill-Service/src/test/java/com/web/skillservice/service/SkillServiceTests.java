package com.web.skillservice.service;

import com.web.skillservice.dto.CreateSkillRequest;
import com.web.skillservice.dto.SkillResponse;
import com.web.skillservice.dto.UpdateSkillRequest;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.CodeEvidenceRepository;
import com.web.skillservice.repository.RoleSkillRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SkillServiceTests {

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private UserSkillRepository userSkillRepository;

    @Mock
    private CodeEvidenceRepository codeEvidenceRepository;

    @Mock
    private RoleSkillRepository roleSkillRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private SkillService skillService;

    @BeforeEach
    void setUp() {
        skillService = new SkillService(
            skillRepository,
            userSkillRepository,
            codeEvidenceRepository,
            roleSkillRepository,
            mapper
        );
    }

    private Skill existingSkill(UUID skillId, String name, SkillCategory category) {
        return Skill.builder()
            .skillId(skillId)
            .skillName(name)
            .category(category)
            .description("Existing description")
            .build();
    }

    @Test
    void createSkillTrimsNameSavesAndReturnsResponse() {
        CreateSkillRequest request = new CreateSkillRequest();
        request.setSkillName("  Java  ");
        request.setCategory(SkillCategory.PROGRAMMING_LANGUAGE);
        request.setDescription("Core Java");

        UUID generatedId = UUID.randomUUID();
        when(skillRepository.existsBySkillNameIgnoreCase("Java")).thenReturn(false);
        when(skillRepository.save(any(Skill.class))).thenAnswer(invocation -> {
            Skill s = invocation.getArgument(0);
            s.setSkillId(generatedId);
            return s;
        });

        SkillResponse response = skillService.createSkill(request);

        assertEquals(generatedId, response.getSkillId());
        assertEquals("Java", response.getSkillName());
        assertEquals(SkillCategory.PROGRAMMING_LANGUAGE, response.getCategory());
    }

    @Test
    void createSkillRejectsDuplicateName() {
        CreateSkillRequest request = new CreateSkillRequest();
        request.setSkillName("java");
        request.setCategory(SkillCategory.PROGRAMMING_LANGUAGE);

        when(skillRepository.existsBySkillNameIgnoreCase("java")).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> skillService.createSkill(request));
        verify(skillRepository, never()).save(any());
    }

    @Test
    void getAllSearchAndCategoryReturnMappedResponses() {
        Skill java = existingSkill(UUID.randomUUID(), "Java", SkillCategory.PROGRAMMING_LANGUAGE);
        when(skillRepository.findAll()).thenReturn(List.of(java));
        when(skillRepository.findBySkillNameContainingIgnoreCase("jav")).thenReturn(List.of(java));
        when(skillRepository.findByCategory(SkillCategory.PROGRAMMING_LANGUAGE)).thenReturn(List.of(java));

        assertEquals(1, skillService.getAllSkills().size());
        assertEquals(1, skillService.searchSkillsByName("  jav ").size());
        assertEquals(1, skillService.getSkillsByCategory(SkillCategory.PROGRAMMING_LANGUAGE).size());

        assertThrows(InvalidRequestException.class, () -> skillService.searchSkillsByName("   "));
    }

    @Test
    void getSkillByIdReturnsResponseOrThrowsNotFound() {
        UUID skillId = UUID.randomUUID();
        when(skillRepository.findById(skillId)).thenReturn(Optional.of(existingSkill(skillId, "Java", SkillCategory.PROGRAMMING_LANGUAGE)));
        assertEquals("Java", skillService.getSkillById(skillId).getSkillName());

        UUID missingId = UUID.randomUUID();
        when(skillRepository.findById(missingId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> skillService.getSkillById(missingId));
    }

    @Test
    void updateSkillAllowsSameNameCaseChangeAndRejectsDuplicateOtherName() {
        UUID skillId = UUID.randomUUID();
        Skill existing = existingSkill(skillId, "Java", SkillCategory.PROGRAMMING_LANGUAGE);
        when(skillRepository.findById(skillId)).thenReturn(Optional.of(existing));
        when(skillRepository.save(any(Skill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateSkillRequest sameNameUpdate = new UpdateSkillRequest();
        sameNameUpdate.setSkillName("JAVA");
        sameNameUpdate.setDescription("Updated");
        SkillResponse response = skillService.updateSkill(skillId, sameNameUpdate);
        assertEquals("JAVA", response.getSkillName());
        assertEquals("Updated", response.getDescription());

        UpdateSkillRequest conflictUpdate = new UpdateSkillRequest();
        conflictUpdate.setSkillName("Python");
        when(skillRepository.existsBySkillNameIgnoreCase("Python")).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> skillService.updateSkill(skillId, conflictUpdate));
    }

    @Test
    void deleteSkillDeletesUnreferencedAndBlocksReferencedSkills() {
        UUID unreferencedId = UUID.randomUUID();
        when(skillRepository.existsById(unreferencedId)).thenReturn(true);
        when(userSkillRepository.existsBySkillSkillId(unreferencedId)).thenReturn(false);
        when(codeEvidenceRepository.existsBySkillSkillId(unreferencedId)).thenReturn(false);
        when(roleSkillRepository.existsBySkillSkillId(unreferencedId)).thenReturn(false);

        skillService.deleteSkill(unreferencedId);
        verify(skillRepository).deleteById(unreferencedId);

        UUID referencedId = UUID.randomUUID();
        when(skillRepository.existsById(referencedId)).thenReturn(true);
        when(userSkillRepository.existsBySkillSkillId(referencedId)).thenReturn(true);
        when(codeEvidenceRepository.existsBySkillSkillId(referencedId)).thenReturn(true);
        when(roleSkillRepository.existsBySkillSkillId(referencedId)).thenReturn(false);

        ResourceConflictException ex = assertThrows(
            ResourceConflictException.class,
            () -> skillService.deleteSkill(referencedId)
        );
        assertTrue(ex.getMessage().contains("UserSkill"));
        assertTrue(ex.getMessage().contains("CodeEvidence"));
        verify(skillRepository, never()).deleteById(referencedId);

        UUID missingId = UUID.randomUUID();
        when(skillRepository.existsById(missingId)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> skillService.deleteSkill(missingId));
    }

    @Test
    void deleteSkillBlocksWhenReferencedByRoleSkill() {
        UUID skillId = UUID.randomUUID();
        when(skillRepository.existsById(skillId)).thenReturn(true);
        when(userSkillRepository.existsBySkillSkillId(skillId)).thenReturn(false);
        when(codeEvidenceRepository.existsBySkillSkillId(skillId)).thenReturn(false);
        when(roleSkillRepository.existsBySkillSkillId(skillId)).thenReturn(true);

        ResourceConflictException ex = assertThrows(
            ResourceConflictException.class,
            () -> skillService.deleteSkill(skillId)
        );
        assertTrue(ex.getMessage().contains("RoleSkill"));
        verify(skillRepository, never()).deleteById(skillId);
    }
}
