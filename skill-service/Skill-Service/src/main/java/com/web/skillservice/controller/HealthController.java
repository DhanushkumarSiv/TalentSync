package com.web.skillservice.controller;

import com.web.skillservice.dto.HealthResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
public class HealthController {

    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private final DataSource dataSource;

    @Value("${spring.application.name:Skill-Service}")
    private String applicationName;

    @GetMapping
    public ResponseEntity<HealthResponseDto> health() {
        boolean databaseUp = isDatabaseHealthy();
        String overallStatus = databaseUp ? "UP" : "DOWN";
        String databaseStatus = databaseUp ? "UP" : "DOWN";

        HealthResponseDto response = new HealthResponseDto(
            overallStatus,
            applicationName,
            databaseStatus,
            LocalDateTime.now()
        );

        HttpStatus status = databaseUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(response);
    }

    private boolean isDatabaseHealthy() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(VALIDATION_TIMEOUT_SECONDS);
        } catch (SQLException ex) {
            log.warn("Database health check failed: {}", ex.getMessage());
            return false;
        }
    }
}
