package com.web.jobservice.service;

import com.web.jobservice.dto.CompanyResponseDto;
import com.web.jobservice.dto.CreateCompanyRequestDto;
import com.web.jobservice.dto.UpdateCompanyRequestDto;
import com.web.jobservice.entity.Company;
import com.web.jobservice.exception.ResourceConflictException;
import com.web.jobservice.exception.ResourceNotFoundException;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.repository.CompanyRepository;
import com.web.jobservice.repository.JobRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final EntityToDto entityToDto;

    public CompanyResponseDto createCompany(@Valid @NotNull CreateCompanyRequestDto request) {
        Company company = entityToDto.toEntity(request);
        company.setCompanyId(UUID.randomUUID());

        LocalDateTime now = LocalDateTime.now();
        company.setCreatedAt(now);
        company.setUpdatedAt(now);

        Company savedCompany = companyRepository.save(company);
        return entityToDto.toResponse(savedCompany);
    }

    public CompanyResponseDto getCompanyById(@NotNull UUID companyId) {
        Company company = findCompanyOrThrow(companyId);
        return entityToDto.toResponse(company);
    }

    public CompanyResponseDto updateCompany(@NotNull UUID companyId, @Valid @NotNull UpdateCompanyRequestDto request) {
        Company existingCompany = findCompanyOrThrow(companyId);

        entityToDto.updateEntityFromDto(request, existingCompany);
        existingCompany.setUpdatedAt(LocalDateTime.now());

        Company updatedCompany = companyRepository.save(existingCompany);
        return entityToDto.toResponse(updatedCompany);
    }

    public void deleteCompany(@NotNull UUID companyId) {
        if (!companyRepository.existsById(companyId)) {
            throw new ResourceNotFoundException("Company not found with id: " + companyId);
        }
        if (jobRepository.existsByCompanyId(companyId)) {
            throw new ResourceConflictException(
                "Cannot delete company with id: " + companyId + " because jobs still reference it."
            );
        }
        companyRepository.deleteById(companyId);
    }

    private Company findCompanyOrThrow(UUID companyId) {
        return companyRepository.findById(companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + companyId));
    }
}
