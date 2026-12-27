package com.web.skillservice.controller;

import com.web.skillservice.dto.CreateTargetRoleRequest;
import com.web.skillservice.dto.TargetRoleResponse;
import com.web.skillservice.dto.UpdateTargetRoleRequest;
import com.web.skillservice.service.TargetRoleService;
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
@RequestMapping("/api/v1/target-roles")
@RequiredArgsConstructor
public class TargetRoleController {

    private final TargetRoleService targetRoleService;

    @PostMapping
    public ResponseEntity<TargetRoleResponse> createTargetRole(@Valid @RequestBody CreateTargetRoleRequest request) {
        TargetRoleResponse created = targetRoleService.createTargetRole(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{roleId}")
            .buildAndExpand(created.getRoleId())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<TargetRoleResponse>> getAllTargetRoles() {
        return ResponseEntity.ok(targetRoleService.getAllTargetRoles());
    }

    @GetMapping("/{roleId}")
    public ResponseEntity<TargetRoleResponse> getTargetRoleById(@PathVariable UUID roleId) {
        return ResponseEntity.ok(targetRoleService.getTargetRoleById(roleId));
    }

    @PutMapping("/{roleId}")
    public ResponseEntity<TargetRoleResponse> updateTargetRole(
        @PathVariable UUID roleId,
        @Valid @RequestBody UpdateTargetRoleRequest request
    ) {
        return ResponseEntity.ok(targetRoleService.updateTargetRole(roleId, request));
    }

    @DeleteMapping("/{roleId}")
    public ResponseEntity<Void> deleteTargetRole(@PathVariable UUID roleId) {
        targetRoleService.deleteTargetRole(roleId);
        return ResponseEntity.noContent().build();
    }
}
