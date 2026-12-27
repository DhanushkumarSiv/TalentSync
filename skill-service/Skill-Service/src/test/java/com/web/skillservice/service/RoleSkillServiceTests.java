package com.web.skillservice.service;

import com.web.skillservice.dto.CreateRoleSkillRequest;
import com.web.skillservice.dto.RoleSkillResponse;
import com.web.skillservice.dto.UpdateRoleSkillRequest;
import com.web.skillservice.entity.RoleSkill;
import com.web.skillservice.entity.Skill;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.enums.ProficiencyLevel;
import com.web.skillservice.enums.SkillCategory;
import com.web.skillservice.exception.InvalidRequestException;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.RoleSkillRepository;
import com.web.skillservice.repository.SkillRepository;
import com.web.skillservice.repository.TargetRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleSkillServiceTests {

    @Mock
    private RoleSkillRepository roleSkillRepository;

    @Mock
    private TargetRoleRepository targetRoleRepository;

    @Mock
    private SkillRepository skillRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private RoleSkillService roleSkillService;

    @BeforeEach
    void setUp() {
        roleSkillService = new RoleSkillService(roleSkillRepository, targetRoleRepository, skillRepository, mapper);
    }

    @Test
    void addRoleSkillValidatesReferencesDuplicatesAndNeverCreatesSkill() {
        UUID roleId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        TargetRole role = TargetRole.builder().roleId(roleId).roleName("Backend Engineer").build();
        Skill skill = Skill.builder().skillId(skillId).skillName("Java").category(SkillCategory.PROGRAMMING_LANGUAGE).build();

        CreateRoleSkillRequest request = new CreateRoleSkillRequest();
        request.setRoleId(roleId);
        request.setSkillId(skillId);
        request.setRequiredLevel(ProficiencyLevel.ADVANCED);
        request.setMandatory(true);

        when(targetRoleRepository.findById(roleId)).thenReturn(Optional.of(role));
        when(skillRepository.findById(skillId)).thenReturn(Optional.of(skill));
        when(roleSkillRepository.existsByTargetRoleRoleIdAndSkillSkillId(roleId, skillId)).thenReturn(false);
        when(roleSkillRepository.save(any(RoleSkill.class))).thenAnswer(invocation -> {
            RoleSkill rs = invocation.getArgument(0);
            rs.setRoleSkillId(UUID.randomUUID());
            return rs;
        });

        RoleSkillResponse created = roleSkillService.addRoleSkill(roleId, request);
        assertEquals(roleId, created.getRoleId());
        assertEquals(skillId, created.getSkillId());
        assertEquals("Java", created.getSkillName());
        assertEquals(ProficiencyLevel.ADVANCED, created.getRequiredLevel());
        assertTrue(created.isMandatory());
        verify(skillRepository, never()).save(any());

        when(roleSkillRepository.existsByTargetRoleRoleIdAndSkillSkillId(roleId, skillId)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> roleSkillService.addRoleSkill(roleId, request));

        assertThrows(InvalidRequestException.class, () -> roleSkillService.addRoleSkill(UUID.randomUUID(), request));
    }

    @Test
    void addRoleSkillRejectsMissingRoleOrSkill() {
        UUID roleId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        CreateRoleSkillRequest request = new CreateRoleSkillRequest();
        request.setRoleId(roleId);
        request.setSkillId(skillId);
        request.setRequiredLevel(ProficiencyLevel.INTERMEDIATE);
        request.setMandatory(false);

        when(targetRoleRepository.findById(roleId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> roleSkillService.addRoleSkill(roleId, request));

        when(targetRoleRepository.findById(roleId)).thenReturn(Optional.of(TargetRole.builder().roleId(roleId).build()));
        when(skillRepository.findById(skillId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> roleSkillService.addRoleSkill(roleId, request));
    }

    @Test
    void getUpdateAndDeleteRoleSkillWork() {
        UUID roleId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();
        RoleSkill existing = RoleSkill.builder()
            .roleSkillId(UUID.randomUUID())
            .targetRole(TargetRole.builder().roleId(roleId).roleName("Backend Engineer").build())
            .skill(Skill.builder().skillId(skillId).skillName("Java").build())
            .requiredLevel(ProficiencyLevel.ADVANCED)
            .mandatory(true)
            .build();

        when(targetRoleRepository.existsById(roleId)).thenReturn(true);
        when(roleSkillRepository.findByTargetRoleRoleId(roleId)).thenReturn(List.of(existing));
        assertEquals(1, roleSkillService.getRoleSkills(roleId).size());

        when(roleSkillRepository.findByTargetRoleRoleIdAndSkillSkillId(roleId, skillId))
            .thenReturn(Optional.of(existing));
        when(roleSkillRepository.save(any(RoleSkill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateRoleSkillRequest update = new UpdateRoleSkillRequest();
        update.setMandatory(false);
        RoleSkillResponse updated = roleSkillService.updateRoleSkill(roleId, skillId, update);
        assertEquals(ProficiencyLevel.ADVANCED, updated.getRequiredLevel());
        assertFalse(updated.isMandatory());

        roleSkillService.deleteRoleSkill(roleId, skillId);
        verify(roleSkillRepository).delete(existing);
        verifyNoInteractions(skillRepository);

        UUID missingRole = UUID.randomUUID();
        when(targetRoleRepository.existsById(missingRole)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> roleSkillService.getRoleSkills(missingRole));
    }
}
