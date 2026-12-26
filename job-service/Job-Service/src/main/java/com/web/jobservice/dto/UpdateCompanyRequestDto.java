package com.web.jobservice.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateCompanyRequestDto {

    @Size(min = 2, max = 150, message = "Company name must be between 2 and 150 characters")
    @Pattern(regexp = ".*\\S.*", message = "Company name must not be blank")
    private String companyName;

    @Size(max = 300, message = "Address must not exceed 300 characters")
    @Pattern(regexp = ".*\\S.*", message = "Address must not be blank")
    private String address;

    @Size(max = 255, message = "Website must not exceed 255 characters")
    @Pattern(regexp = "^https?://.+", message = "Website must start with http:// or https://")
    private String website;
}
