package com.web.skillservice.repository;

import com.web.skillservice.entity.Skill;
import com.web.skillservice.enums.SkillCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SkillRepository extends JpaRepository<Skill, UUID> {

    Optional<Skill> findBySkillNameIgnoreCase(String skillName);

    boolean existsBySkillNameIgnoreCase(String skillName);

    List<Skill> findBySkillNameContainingIgnoreCase(String name);

    List<Skill> findByCategory(SkillCategory category);
}
