package com.web.jobservice.dto;

import com.web.jobservice.entity.JobStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateJobStatusRequestDto {

    @NotNull(message = "Job status is required")
    private JobStatus status;
}
