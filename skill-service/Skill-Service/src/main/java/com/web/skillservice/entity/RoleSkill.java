package com.web.skillservice.entity;

import com.web.skillservice.enums.ProficiencyLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
    name = "role_skills",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_role_skills_role_skill", columnNames = {"role_id", "skill_id"})
    },
    indexes = {
        @Index(name = "idx_role_skills_role_id", columnList = "role_id"),
        @Index(name = "idx_role_skills_skill_id", columnList = "skill_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "role_skill_id", nullable = false, updatable = false)
    private UUID roleSkillId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "role_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_role_skills_target_role")
    )
    private TargetRole targetRole;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "skill_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_role_skills_skill")
    )
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_level", nullable = false, length = 30)
    private ProficiencyLevel requiredLevel;

    @Column(name = "mandatory", nullable = false)
    private boolean mandatory;
}
