package com.web.jobservice.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Document(collection = "jobs")
public class Job {

    @Id
    private UUID jobId = UUID.randomUUID();

    @Indexed
    private UUID companyId;

    @Indexed
    private UUID recruiterId;

    private String title;

    private String description;

    @Indexed
    private JobType jobType;

    @Indexed
    private String location;

    private String salary;

    @Indexed
    private JobStatus status;

    @Indexed
    private List<String> requiredSkills;

    @Indexed
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
