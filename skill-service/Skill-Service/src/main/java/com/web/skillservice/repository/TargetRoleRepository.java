package com.web.skillservice.repository;

import com.web.skillservice.entity.TargetRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TargetRoleRepository extends JpaRepository<TargetRole, UUID> {

    Optional<TargetRole> findByRoleNameIgnoreCase(String roleName);

    boolean existsByRoleNameIgnoreCase(String roleName);
}
