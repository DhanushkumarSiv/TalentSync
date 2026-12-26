package com.web.jobservice.service;

import com.web.jobservice.dto.CreateJobRequestDto;
import com.web.jobservice.dto.JobResponseDto;
import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.dto.PagedResponseDto;
import com.web.jobservice.dto.UpdateJobRequestDto;
import com.web.jobservice.entity.Job;
import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.exception.InvalidRequestException;
import com.web.jobservice.exception.ResourceNotFoundException;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.repository.CompanyRepository;
import com.web.jobservice.repository.JobRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class JobService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
        "createdAt",
        "updatedAt",
        "title",
        "status",
        "jobType",
        "location"
    );

    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final EntityToDto entityToDto;

    public JobResponseDto createJob(@Valid @NotNull CreateJobRequestDto request) {
        if (!companyRepository.existsById(request.getCompanyId())) {
            throw new ResourceNotFoundException("Company not found with id: " + request.getCompanyId());
        }

        Job job = entityToDto.toEntity(request);
        job.setJobId(UUID.randomUUID());
        job.setStatus(JobStatus.OPEN);

        LocalDateTime now = LocalDateTime.now();
        job.setCreatedAt(now);
        job.setUpdatedAt(now);

        Job savedJob = jobRepository.save(job);
        return entityToDto.toResponse(savedJob);
    }

    public JobResponseDto getJobById(@NotNull UUID jobId) {
        Job job = findJobOrThrow(jobId);
        return entityToDto.toResponse(job);
    }

    public PagedResponseDto<JobResponseDto> searchJobs(@Valid @NotNull JobSearchCriteriaDto criteria) {
        if (criteria.getPage() < 0) {
            throw new InvalidRequestException("Page index must be 0 or greater.");
        }
        if (criteria.getSize() < 1 || criteria.getSize() > 100) {
            throw new InvalidRequestException("Page size must be between 1 and 100.");
        }

        String sortBy = criteria.getSortBy();
        if (sortBy == null || !ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new InvalidRequestException(
                "Invalid sortBy field '" + sortBy + "'. Allowed fields: " + ALLOWED_SORT_FIELDS
            );
        }

        Sort.Direction direction = criteria.getDirection() != null ? criteria.getDirection() : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(criteria.getPage(), criteria.getSize(), Sort.by(direction, sortBy));

        Page<Job> jobPage = jobRepository.searchJobs(criteria, pageable);
        List<JobResponseDto> content = jobPage.getContent().stream()
            .map(entityToDto::toResponse)
            .toList();

        return new PagedResponseDto<>(
            content,
            jobPage.getNumber(),
            jobPage.getSize(),
            jobPage.getTotalElements(),
            jobPage.getTotalPages(),
            jobPage.isFirst(),
            jobPage.isLast()
        );
    }

    public JobResponseDto updateJob(@NotNull UUID jobId, @Valid @NotNull UpdateJobRequestDto request) {
        Job existingJob = findJobOrThrow(jobId);

        entityToDto.updateEntityFromDto(request, existingJob);
        existingJob.setUpdatedAt(LocalDateTime.now());

        Job updatedJob = jobRepository.save(existingJob);
        return entityToDto.toResponse(updatedJob);
    }

    public void deleteJob(@NotNull UUID jobId) {
        if (!jobRepository.existsById(jobId)) {
            throw new ResourceNotFoundException("Job not found with id: " + jobId);
        }
        jobRepository.deleteById(jobId);
    }

    public JobResponseDto updateJobStatus(@NotNull UUID jobId, @NotNull JobStatus status) {
        Job existingJob = findJobOrThrow(jobId);
        existingJob.setStatus(status);
        existingJob.setUpdatedAt(LocalDateTime.now());

        Job updatedJob = jobRepository.save(existingJob);
        return entityToDto.toResponse(updatedJob);
    }

    private Job findJobOrThrow(UUID jobId) {
        return jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));
    }
}
