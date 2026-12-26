package com.web.jobservice.dto;

import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class JobResponseDto {

    private UUID jobId;

    private UUID companyId;

    private UUID recruiterId;

    private String title;

    private String description;

    private JobType jobType;

    private String location;

    private String salary;

    private JobStatus status;

    private List<String> requiredSkills;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
