package com.web.jobservice.controller;

import com.web.jobservice.dto.CompanyResponseDto;
import com.web.jobservice.dto.CreateCompanyRequestDto;
import com.web.jobservice.dto.UpdateCompanyRequestDto;
import com.web.jobservice.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    @PostMapping
    public ResponseEntity<CompanyResponseDto> createCompany(@Valid @RequestBody CreateCompanyRequestDto request) {
        CompanyResponseDto created = companyService.createCompany(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{companyId}")
            .buildAndExpand(created.getCompanyId())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{companyId}")
    public ResponseEntity<CompanyResponseDto> getCompanyById(@PathVariable UUID companyId) {
        return ResponseEntity.ok(companyService.getCompanyById(companyId));
    }

    @PutMapping("/{companyId}")
    public ResponseEntity<CompanyResponseDto> updateCompany(
        @PathVariable UUID companyId,
        @Valid @RequestBody UpdateCompanyRequestDto request
    ) {
        return ResponseEntity.ok(companyService.updateCompany(companyId, request));
    }

    @DeleteMapping("/{companyId}")
    public ResponseEntity<Void> deleteCompany(@PathVariable UUID companyId) {
        companyService.deleteCompany(companyId);
        return ResponseEntity.noContent().build();
    }
}
