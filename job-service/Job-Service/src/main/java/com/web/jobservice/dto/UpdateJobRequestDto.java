package com.web.jobservice.dto;

import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateJobRequestDto {

    @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
    @Pattern(regexp = ".*\\S.*", message = "Title must not be blank")
    private String title;

    @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
    @Pattern(regexp = "(?s).*\\S.*", message = "Description must not be blank")
    private String description;

    private JobType jobType;

    @Size(max = 200, message = "Location must not exceed 200 characters")
    @Pattern(regexp = ".*\\S.*", message = "Location must not be blank")
    private String location;

    @Size(max = 100, message = "Salary must not exceed 100 characters")
    @Pattern(
        regexp = "^(?i)[\\p{Sc}]?\\s?\\d+(?:[,.]\\d+)*[kKmM]?(?:\\s?(?:-|to)\\s?[\\p{Sc}]?\\s?\\d+(?:[,.]\\d+)*[kKmM]?)?(?:\\s+[A-Z]{3})?(?:\\s*/\\s*(?:year|yr|month|mo|hour|hr))?$",
        message = "Salary must be a valid amount or range (e.g., '$120k-$140k', '100000 - 120000 USD', '80/hour')"
    )
    private String salary;

    private JobStatus status;

    @Size(min = 1, max = 50, message = "Required skills must contain between 1 and 50 items")
    private List<
        @NotBlank(message = "Skill must not be blank")
        @Size(max = 100, message = "Each skill must not exceed 100 characters")
        String
    > requiredSkills;
}
