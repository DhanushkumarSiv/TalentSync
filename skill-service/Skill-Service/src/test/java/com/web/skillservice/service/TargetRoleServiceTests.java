package com.web.skillservice.service;

import com.web.skillservice.dto.CreateTargetRoleRequest;
import com.web.skillservice.dto.TargetRoleResponse;
import com.web.skillservice.dto.UpdateTargetRoleRequest;
import com.web.skillservice.entity.TargetRole;
import com.web.skillservice.exception.ResourceConflictException;
import com.web.skillservice.exception.ResourceNotFoundException;
import com.web.skillservice.mapper.SkillServiceMapper;
import com.web.skillservice.mapper.SkillServiceMapperImpl;
import com.web.skillservice.repository.RoleSkillRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TargetRoleServiceTests {

    @Mock
    private TargetRoleRepository targetRoleRepository;

    @Mock
    private RoleSkillRepository roleSkillRepository;

    private final SkillServiceMapper mapper = new SkillServiceMapperImpl();

    private TargetRoleService targetRoleService;

    @BeforeEach
    void setUp() {
        targetRoleService = new TargetRoleService(targetRoleRepository, roleSkillRepository, mapper);
    }

    @Test
    void createGetUpdateAndRejectDuplicates() {
        CreateTargetRoleRequest create = new CreateTargetRoleRequest();
        create.setRoleName("  Backend Engineer  ");
        create.setDescription("API engineering");

        UUID roleId = UUID.randomUUID();
        when(targetRoleRepository.existsByRoleNameIgnoreCase("Backend Engineer")).thenReturn(false);
        when(targetRoleRepository.save(any(TargetRole.class))).thenAnswer(invocation -> {
            TargetRole r = invocation.getArgument(0);
            r.setRoleId(roleId);
            return r;
        });

        TargetRoleResponse created = targetRoleService.createTargetRole(create);
        assertEquals(roleId, created.getRoleId());
        assertEquals("Backend Engineer", created.getRoleName());

        when(targetRoleRepository.existsByRoleNameIgnoreCase("Backend Engineer")).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> targetRoleService.createTargetRole(create));

        TargetRole existing = TargetRole.builder()
            .roleId(roleId)
            .roleName("Backend Engineer")
            .description("API engineering")
            .build();
        when(targetRoleRepository.findAll()).thenReturn(List.of(existing));
        when(targetRoleRepository.findById(roleId)).thenReturn(Optional.of(existing));

        assertEquals(1, targetRoleService.getAllTargetRoles().size());
        assertEquals("Backend Engineer", targetRoleService.getTargetRoleById(roleId).getRoleName());

        UpdateTargetRoleRequest update = new UpdateTargetRoleRequest();
        update.setRoleName("Staff Backend Engineer");
        when(targetRoleRepository.existsByRoleNameIgnoreCase("Staff Backend Engineer")).thenReturn(false);
        TargetRoleResponse updated = targetRoleService.updateTargetRole(roleId, update);
        assertEquals("Staff Backend Engineer", updated.getRoleName());
        assertEquals("API engineering", updated.getDescription());

        UpdateTargetRoleRequest conflictUpdate = new UpdateTargetRoleRequest();
        conflictUpdate.setRoleName("Platform Engineer");
        when(targetRoleRepository.existsByRoleNameIgnoreCase("Platform Engineer")).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> targetRoleService.updateTargetRole(roleId, conflictUpdate));

        UUID missingId = UUID.randomUUID();
        when(targetRoleRepository.findById(missingId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> targetRoleService.getTargetRoleById(missingId));
    }

    @Test
    void deleteTargetRoleGuardsReferencedMappings() {
        UUID roleId = UUID.randomUUID();
        when(targetRoleRepository.existsById(roleId)).thenReturn(true);
        when(roleSkillRepository.existsByTargetRoleRoleId(roleId)).thenReturn(false);

        targetRoleService.deleteTargetRole(roleId);
        verify(targetRoleRepository).deleteById(roleId);

        UUID referencedId = UUID.randomUUID();
        when(targetRoleRepository.existsById(referencedId)).thenReturn(true);
        when(roleSkillRepository.existsByTargetRoleRoleId(referencedId)).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> targetRoleService.deleteTargetRole(referencedId));
        verify(targetRoleRepository, never()).deleteById(referencedId);

        UUID missingId = UUID.randomUUID();
        when(targetRoleRepository.existsById(missingId)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> targetRoleService.deleteTargetRole(missingId));
    }
}
