package com.web.skillservice.repository;

import com.web.skillservice.entity.RoleSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleSkillRepository extends JpaRepository<RoleSkill, UUID> {

    List<RoleSkill> findByTargetRoleRoleId(UUID roleId);

    List<RoleSkill> findBySkillSkillId(UUID skillId);

    Optional<RoleSkill> findByTargetRoleRoleIdAndSkillSkillId(UUID roleId, UUID skillId);

    boolean existsByTargetRoleRoleIdAndSkillSkillId(UUID roleId, UUID skillId);

    boolean existsBySkillSkillId(UUID skillId);

    boolean existsByTargetRoleRoleId(UUID roleId);
}
