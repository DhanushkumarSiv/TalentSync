package com.web.skillservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class HealthResponseDto {

    private String status;
    private String service;
    private String database;
    private LocalDateTime timestamp;
}
