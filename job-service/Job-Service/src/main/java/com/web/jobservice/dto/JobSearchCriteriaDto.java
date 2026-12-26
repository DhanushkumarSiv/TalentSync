package com.web.jobservice.dto;

import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.UUID;

@Data
public class JobSearchCriteriaDto {

    private UUID companyId;

    private UUID recruiterId;

    private JobStatus status;

    private JobType jobType;

    @Size(max = 200, message = "Location filter must not exceed 200 characters")
    private String location;

    @Size(max = 200, message = "Search query must not exceed 200 characters")
    private String search;

    @Size(max = 20, message = "At most 20 skill filters are allowed")
    private List<@Size(max = 100, message = "Each skill filter must not exceed 100 characters") String> skills;

    @Min(value = 0, message = "Page index must be 0 or greater")
    private int page = 0;

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size must not exceed 100")
    private int size = 10;

    @NotBlank(message = "Sort field must not be blank")
    private String sortBy = "createdAt";

    private Sort.Direction direction = Sort.Direction.DESC;
}
