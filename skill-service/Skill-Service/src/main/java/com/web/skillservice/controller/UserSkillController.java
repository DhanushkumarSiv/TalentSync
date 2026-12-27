package com.web.skillservice.controller;

import com.web.skillservice.dto.AddUserSkillRequest;
import com.web.skillservice.dto.UpdateUserSkillRequest;
import com.web.skillservice.dto.UserSkillResponse;
import com.web.skillservice.service.UserSkillService;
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

/**
 * REST endpoints for candidate self-declared skills.
 *
 * <p><strong>Temporary Phase 2 limitation:</strong> Authentication and authorization are
 * intentionally deferred. Do not trust the path {@code userId} as a production identity until
 * JWT / API Gateway security is integrated.
 */
@RestController
@RequestMapping("/api/v1/users/{userId}/skills")
@RequiredArgsConstructor
public class UserSkillController {

    private final UserSkillService userSkillService;

    @PostMapping
    public ResponseEntity<UserSkillResponse> addUserSkill(
        @PathVariable UUID userId,
        @Valid @RequestBody AddUserSkillRequest request
    ) {
        UserSkillResponse created = userSkillService.addUserSkill(userId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{skillId}")
            .buildAndExpand(created.getSkillId())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<UserSkillResponse>> getUserSkills(@PathVariable UUID userId) {
        return ResponseEntity.ok(userSkillService.getUserSkills(userId));
    }

    @GetMapping("/{skillId}")
    public ResponseEntity<UserSkillResponse> getUserSkill(
        @PathVariable UUID userId,
        @PathVariable UUID skillId
    ) {
        return ResponseEntity.ok(userSkillService.getUserSkill(userId, skillId));
    }

    @PutMapping("/{skillId}")
    public ResponseEntity<UserSkillResponse> updateDeclaredLevel(
        @PathVariable UUID userId,
        @PathVariable UUID skillId,
        @Valid @RequestBody UpdateUserSkillRequest request
    ) {
        return ResponseEntity.ok(userSkillService.updateDeclaredLevel(userId, skillId, request));
    }

    @DeleteMapping("/{skillId}")
    public ResponseEntity<Void> deleteUserSkill(
        @PathVariable UUID userId,
        @PathVariable UUID skillId
    ) {
        userSkillService.deleteUserSkill(userId, skillId);
        return ResponseEntity.noContent().build();
    }
}
