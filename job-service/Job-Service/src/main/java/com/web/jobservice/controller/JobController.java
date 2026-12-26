package com.web.jobservice.controller;

import com.web.jobservice.dto.CreateJobRequestDto;
import com.web.jobservice.dto.JobResponseDto;
import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.dto.PagedResponseDto;
import com.web.jobservice.dto.UpdateJobRequestDto;
import com.web.jobservice.dto.UpdateJobStatusRequestDto;
import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import com.web.jobservice.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @PostMapping
    public ResponseEntity<JobResponseDto> createJob(@Valid @RequestBody CreateJobRequestDto request) {
        JobResponseDto created = jobService.createJob(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{jobId}")
            .buildAndExpand(created.getJobId())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<PagedResponseDto<JobResponseDto>> searchJobs(
        @RequestParam(required = false) UUID companyId,
        @RequestParam(required = false) UUID recruiterId,
        @RequestParam(required = false) JobStatus status,
        @RequestParam(required = false) JobType jobType,
        @RequestParam(required = false) String location,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) List<String> skills,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {
        JobSearchCriteriaDto criteria = new JobSearchCriteriaDto();
        criteria.setCompanyId(companyId);
        criteria.setRecruiterId(recruiterId);
        criteria.setStatus(status);
        criteria.setJobType(jobType);
        criteria.setLocation(location);
        criteria.setSearch(search);
        criteria.setSkills(skills);
        criteria.setPage(page);
        criteria.setSize(size);
        criteria.setSortBy(sortBy);
        criteria.setDirection(direction);

        return ResponseEntity.ok(jobService.searchJobs(criteria));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobResponseDto> getJobById(@PathVariable UUID jobId) {
        return ResponseEntity.ok(jobService.getJobById(jobId));
    }

    @PutMapping("/{jobId}")
    public ResponseEntity<JobResponseDto> updateJob(
        @PathVariable UUID jobId,
        @Valid @RequestBody UpdateJobRequestDto request
    ) {
        return ResponseEntity.ok(jobService.updateJob(jobId, request));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(@PathVariable UUID jobId) {
        jobService.deleteJob(jobId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{jobId}/status")
    public ResponseEntity<JobResponseDto> updateJobStatus(
        @PathVariable UUID jobId,
        @Valid @RequestBody UpdateJobStatusRequestDto request
    ) {
        return ResponseEntity.ok(jobService.updateJobStatus(jobId, request.getStatus()));
    }
}
