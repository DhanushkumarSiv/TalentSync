package com.web.jobservice.entity;

import lombok.Data;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Document(collection = "companies")
public class Company {

    @Id
    private UUID companyId = UUID.randomUUID();

    private String companyName;

    private String address;

    private String website;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
