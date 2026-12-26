package com.web.jobservice.repository;

import com.web.jobservice.entity.Job;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JobRepository extends MongoRepository<Job, UUID>, JobSearchRepository {

    boolean existsByCompanyId(UUID companyId);
}
