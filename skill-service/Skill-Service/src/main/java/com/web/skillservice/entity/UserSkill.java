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
    name = "user_skills",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_skills_user_skill", columnNames = {"user_id", "skill_id"})
    },
    indexes = {
        @Index(name = "idx_user_skills_user_id", columnList = "user_id"),
        @Index(name = "idx_user_skills_skill_id", columnList = "skill_id"),
        @Index(name = "idx_user_skills_verified", columnList = "verified")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_skill_id", nullable = false, updatable = false)
    private UUID userSkillId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "skill_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_user_skills_skill")
    )
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "declared_level", length = 30)
    private ProficiencyLevel declaredLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "verified_level", length = 30)
    private ProficiencyLevel verifiedLevel;

    @Builder.Default
    @Column(name = "verified", nullable = false)
    private boolean verified = false;

    @Column(name = "confidence_score")
    private Float confidenceScore;
}
