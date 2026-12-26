package com.web.jobservice.repository;

import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface JobSearchRepository {

    Page<Job> searchJobs(JobSearchCriteriaDto criteria, Pageable pageable);
}
