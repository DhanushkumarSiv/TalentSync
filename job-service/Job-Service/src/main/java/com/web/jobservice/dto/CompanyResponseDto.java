package com.web.jobservice.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class CompanyResponseDto {

    private UUID companyId;

    private String companyName;

    private String address;

    private String website;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
