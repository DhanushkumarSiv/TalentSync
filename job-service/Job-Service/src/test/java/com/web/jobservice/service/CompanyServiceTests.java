package com.web.jobservice.service;

import com.web.jobservice.dto.CompanyResponseDto;
import com.web.jobservice.dto.CreateCompanyRequestDto;
import com.web.jobservice.dto.UpdateCompanyRequestDto;
import com.web.jobservice.entity.Company;
import com.web.jobservice.exception.ResourceConflictException;
import com.web.jobservice.exception.ResourceNotFoundException;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.mapper.EntityToDtoImpl;
import com.web.jobservice.repository.CompanyRepository;
import com.web.jobservice.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanyServiceTests {

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private JobRepository jobRepository;

    private final EntityToDto entityToDto = new EntityToDtoImpl();

    private CompanyService companyService;

    @BeforeEach
    void setUp() {
        companyService = new CompanyService(companyRepository, jobRepository, entityToDto);
    }

    private CreateCompanyRequestDto validCreateRequest() {
        CreateCompanyRequestDto request = new CreateCompanyRequestDto();
        request.setCompanyName("Acme Labs");
        request.setAddress("123 Innovation Way, Bengaluru");
        request.setWebsite("https://acmelabs.example.com");
        return request;
    }

    private Company existingCompany(UUID companyId, LocalDateTime createdAt, LocalDateTime updatedAt) {
        Company company = new Company();
        company.setCompanyId(companyId);
        company.setCompanyName("Acme Labs");
        company.setAddress("123 Innovation Way, Bengaluru");
        company.setWebsite("https://acmelabs.example.com");
        company.setCreatedAt(createdAt);
        company.setUpdatedAt(updatedAt);
        return company;
    }

    @Test
    void createCompanyAssignsUuidSetsTimestampsAndMapsSavedEntity() {
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompanyResponseDto response = companyService.createCompany(validCreateRequest());

        ArgumentCaptor<Company> captor = ArgumentCaptor.forClass(Company.class);
        verify(companyRepository).save(captor.capture());

        Company saved = captor.getValue();
        assertNotNull(saved.getCompanyId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(saved.getCompanyId(), response.getCompanyId());
        assertEquals("Acme Labs", response.getCompanyName());
        assertEquals("https://acmelabs.example.com", response.getWebsite());
    }

    @Test
    void getCompanyByIdReturnsCompanyOrThrowsNotFound() {
        UUID companyId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        when(companyRepository.findById(companyId)).thenReturn(Optional.of(existingCompany(companyId, now, now)));

        CompanyResponseDto response = companyService.getCompanyById(companyId);
        assertEquals(companyId, response.getCompanyId());

        UUID missingId = UUID.randomUUID();
        when(companyRepository.findById(missingId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> companyService.getCompanyById(missingId));
    }

    @Test
    void updateCompanyPreservesIdAndCreatedAtAndUpdatesPermittedFields() {
        UUID companyId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now().minusDays(4);
        LocalDateTime previousUpdatedAt = LocalDateTime.now().minusDays(1);
        Company existing = existingCompany(companyId, createdAt, previousUpdatedAt);

        UpdateCompanyRequestDto request = new UpdateCompanyRequestDto();
        request.setCompanyName("Acme Global Labs");
        request.setWebsite("https://global.acmelabs.example.com");

        when(companyRepository.findById(companyId)).thenReturn(Optional.of(existing));
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompanyResponseDto response = companyService.updateCompany(companyId, request);

        assertEquals(companyId, response.getCompanyId());
        assertEquals("Acme Global Labs", response.getCompanyName());
        assertEquals("123 Innovation Way, Bengaluru", response.getAddress());
        assertEquals("https://global.acmelabs.example.com", response.getWebsite());
        assertEquals(createdAt, response.getCreatedAt());
        assertTrue(response.getUpdatedAt().isAfter(previousUpdatedAt));
    }

    @Test
    void deleteCompanyDeletesWhenNoJobsReferenceIt() {
        UUID companyId = UUID.randomUUID();
        when(companyRepository.existsById(companyId)).thenReturn(true);
        when(jobRepository.existsByCompanyId(companyId)).thenReturn(false);

        companyService.deleteCompany(companyId);

        verify(companyRepository).existsById(companyId);
        verify(jobRepository).existsByCompanyId(companyId);
        verify(companyRepository).deleteById(companyId);
        verifyNoMoreInteractions(companyRepository);
    }

    @Test
    void deleteCompanyThrowsConflictWhenJobsStillReferenceIt() {
        UUID companyId = UUID.randomUUID();
        when(companyRepository.existsById(companyId)).thenReturn(true);
        when(jobRepository.existsByCompanyId(companyId)).thenReturn(true);

        ResourceConflictException ex = assertThrows(
            ResourceConflictException.class,
            () -> companyService.deleteCompany(companyId)
        );

        assertTrue(ex.getMessage().contains(companyId.toString()));
        verify(companyRepository, never()).deleteById(any());
    }

    @Test
    void deleteCompanyThrowsNotFoundWhenCompanyDoesNotExist() {
        UUID companyId = UUID.randomUUID();
        when(companyRepository.existsById(companyId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> companyService.deleteCompany(companyId));
        verify(companyRepository, never()).deleteById(any());
        verifyNoInteractions(jobRepository);
    }
}
