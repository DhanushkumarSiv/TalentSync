package com.web.jobservice.dto;

import com.web.jobservice.entity.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CreateJobRequestDto {

    @NotNull(message = "Company ID is required")
    private UUID companyId;

    @NotNull(message = "Recruiter ID is required")
    private UUID recruiterId;

    @NotBlank(message = "Title is required")
    @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
    private String description;

    @NotNull(message = "Job type is required")
    private JobType jobType;

    @NotBlank(message = "Location is required")
    @Size(max = 200, message = "Location must not exceed 200 characters")
    private String location;

    @Size(max = 100, message = "Salary must not exceed 100 characters")
    @Pattern(
        regexp = "^(?i)[\\p{Sc}]?\\s?\\d+(?:[,.]\\d+)*[kKmM]?(?:\\s?(?:-|to)\\s?[\\p{Sc}]?\\s?\\d+(?:[,.]\\d+)*[kKmM]?)?(?:\\s+[A-Z]{3})?(?:\\s*/\\s*(?:year|yr|month|mo|hour|hr))?$",
        message = "Salary must be a valid amount or range (e.g., '$120k-$140k', '100000 - 120000 USD', '80/hour')"
    )
    private String salary;

    @NotEmpty(message = "At least one required skill must be provided")
    @Size(max = 50, message = "At most 50 required skills are allowed")
    private List<
        @NotBlank(message = "Skill must not be blank")
        @Size(max = 100, message = "Each skill must not exceed 100 characters")
        String
    > requiredSkills;
}
