package com.web.skillservice.repository;

import com.web.skillservice.entity.UserSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserSkillRepository extends JpaRepository<UserSkill, UUID> {

    List<UserSkill> findByUserId(UUID userId);

    Optional<UserSkill> findByUserIdAndSkillSkillId(UUID userId, UUID skillId);

    List<UserSkill> findBySkillSkillId(UUID skillId);

    boolean existsByUserIdAndSkillSkillId(UUID userId, UUID skillId);

    boolean existsBySkillSkillId(UUID skillId);

    List<UserSkill> findByVerified(boolean verified);

    List<UserSkill> findByUserIdAndVerified(UUID userId, boolean verified);
}
