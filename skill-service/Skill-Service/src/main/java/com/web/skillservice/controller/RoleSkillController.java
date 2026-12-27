package com.web.skillservice.controller;

import com.web.skillservice.dto.CreateRoleSkillRequest;
import com.web.skillservice.dto.RoleSkillResponse;
import com.web.skillservice.dto.UpdateRoleSkillRequest;
import com.web.skillservice.service.RoleSkillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/target-roles/{roleId}/skills")
@RequiredArgsConstructor
public class RoleSkillController {

    private final RoleSkillService roleSkillService;

    @PostMapping
    public ResponseEntity<RoleSkillResponse> addRoleSkill(
        @PathVariable UUID roleId,
        @Valid @RequestBody CreateRoleSkillRequest request
    ) {
        RoleSkillResponse created = roleSkillService.addRoleSkill(roleId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{skillId}")
            .buildAndExpand(created.getSkillId())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<RoleSkillResponse>> getRoleSkills(@PathVariable UUID roleId) {
        return ResponseEntity.ok(roleSkillService.getRoleSkills(roleId));
    }

    @PutMapping("/{skillId}")
    public ResponseEntity<RoleSkillResponse> updateRoleSkill(
        @PathVariable UUID roleId,
        @PathVariable UUID skillId,
        @Valid @RequestBody UpdateRoleSkillRequest request
    ) {
        return ResponseEntity.ok(roleSkillService.updateRoleSkill(roleId, skillId, request));
    }

    @DeleteMapping("/{skillId}")
    public ResponseEntity<Void> deleteRoleSkill(
        @PathVariable UUID roleId,
        @PathVariable UUID skillId
    ) {
        roleSkillService.deleteRoleSkill(roleId, skillId);
        return ResponseEntity.noContent().build();
    }
}
