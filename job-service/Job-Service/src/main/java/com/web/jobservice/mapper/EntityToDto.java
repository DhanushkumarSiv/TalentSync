package com.web.jobservice.mapper;

import com.web.jobservice.dto.CompanyResponseDto;
import com.web.jobservice.dto.CreateCompanyRequestDto;
import com.web.jobservice.dto.CreateJobRequestDto;
import com.web.jobservice.dto.JobResponseDto;
import com.web.jobservice.dto.UpdateCompanyRequestDto;
import com.web.jobservice.dto.UpdateJobRequestDto;
import com.web.jobservice.entity.Company;
import com.web.jobservice.entity.Job;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface EntityToDto {

    JobResponseDto toResponse(Job job);

    @Mapping(target = "jobId", ignore = true)
    @Mapping(target = "status", constant = "OPEN")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Job toEntity(CreateJobRequestDto request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "jobId", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    @Mapping(target = "recruiterId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDto(UpdateJobRequestDto request, @MappingTarget Job job);

    CompanyResponseDto toResponse(Company company);

    @Mapping(target = "companyId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Company toEntity(CreateCompanyRequestDto request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "companyId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDto(UpdateCompanyRequestDto request, @MappingTarget Company company);
}
