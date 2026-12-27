package com.web.skillservice.repository;

import com.web.skillservice.entity.ProcessedAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ProcessedAnalysisRepository extends JpaRepository<ProcessedAnalysis, UUID> {
}
