package com.web.skillservice.repository;

import com.web.skillservice.entity.CodeEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CodeEvidenceRepository extends JpaRepository<CodeEvidence, UUID> {

    List<CodeEvidence> findByCommitId(UUID commitId);

    List<CodeEvidence> findByCommitIdOrderByVerifiedAtDesc(UUID commitId);

    List<CodeEvidence> findBySkillSkillId(UUID skillId);

    List<CodeEvidence> findBySkillSkillIdOrderByVerifiedAtDesc(UUID skillId);

    List<CodeEvidence> findByCommitIdAndSkillSkillId(UUID commitId, UUID skillId);

    boolean existsBySkillSkillId(UUID skillId);
}
