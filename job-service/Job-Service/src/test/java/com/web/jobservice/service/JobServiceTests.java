package com.web.jobservice.service;

import com.web.jobservice.dto.CreateJobRequestDto;
import com.web.jobservice.dto.JobResponseDto;
import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.dto.PagedResponseDto;
import com.web.jobservice.dto.UpdateJobRequestDto;
import com.web.jobservice.entity.Job;
import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import com.web.jobservice.exception.InvalidRequestException;
import com.web.jobservice.exception.ResourceNotFoundException;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.mapper.EntityToDtoImpl;
import com.web.jobservice.repository.CompanyRepository;
import com.web.jobservice.repository.JobRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.executable.ExecutableValidator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
class JobServiceTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private JobRepository jobRepository;

    private final EntityToDto entityToDto = new EntityToDtoImpl();

    private JobService jobService;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {
        jobService = new JobService(companyRepository, jobRepository, entityToDto);
    }

    private CreateJobRequestDto validCreateRequest(UUID companyId, UUID recruiterId) {
        CreateJobRequestDto request = new CreateJobRequestDto();
        request.setCompanyId(companyId);
        request.setRecruiterId(recruiterId);
        request.setTitle("Backend Engineer");
        request.setDescription("Build scalable Spring Boot microservices for TalentSync.");
        request.setJobType(JobType.FULL_TIME);
        request.setLocation("Remote");
        request.setSalary("$120k-$140k");
        request.setRequiredSkills(List.of("Java", "Spring Boot", "MongoDB"));
        return request;
    }

    private Job existingJob(UUID jobId, UUID companyId, UUID recruiterId, LocalDateTime createdAt, LocalDateTime updatedAt) {
        Job job = new Job();
        job.setJobId(jobId);
        job.setCompanyId(companyId);
        job.setRecruiterId(recruiterId);
        job.setTitle("Backend Engineer");
        job.setDescription("Build scalable Spring Boot microservices for TalentSync.");
        job.setJobType(JobType.FULL_TIME);
        job.setLocation("Remote");
        job.setSalary("$120k-$140k");
        job.setStatus(JobStatus.OPEN);
        job.setRequiredSkills(new ArrayList<>(List.of("Java", "Spring Boot")));
        job.setCreatedAt(createdAt);
        job.setUpdatedAt(updatedAt);
        return job;
    }

    @Test
    void createJobValidatesCompanyAssignsUuidDefaultsStatusSetsTimestampsAndMapsSavedEntity() {
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();
        CreateJobRequestDto request = validCreateRequest(companyId, recruiterId);

        when(companyRepository.existsById(companyId)).thenReturn(true);
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> {
            Job toSave = invocation.getArgument(0);
            Job persistedCopy = new Job();
            persistedCopy.setJobId(toSave.getJobId());
            persistedCopy.setCompanyId(toSave.getCompanyId());
            persistedCopy.setRecruiterId(toSave.getRecruiterId());
            persistedCopy.setTitle("Persisted: " + toSave.getTitle());
            persistedCopy.setDescription(toSave.getDescription());
            persistedCopy.setJobType(toSave.getJobType());
            persistedCopy.setLocation(toSave.getLocation());
            persistedCopy.setSalary(toSave.getSalary());
            persistedCopy.setStatus(toSave.getStatus());
            persistedCopy.setRequiredSkills(new ArrayList<>(toSave.getRequiredSkills()));
            persistedCopy.setCreatedAt(toSave.getCreatedAt());
            persistedCopy.setUpdatedAt(toSave.getUpdatedAt());
            return persistedCopy;
        });

        JobResponseDto response = jobService.createJob(request);

        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(companyRepository).existsById(companyId);
        verify(jobRepository).save(jobCaptor.capture());

        Job savedInput = jobCaptor.getValue();
        assertNotNull(savedInput.getJobId());
        assertEquals(companyId, savedInput.getCompanyId());
        assertEquals(recruiterId, savedInput.getRecruiterId());
        assertEquals(List.of("Java", "Spring Boot", "MongoDB"), savedInput.getRequiredSkills());
        assertEquals(JobStatus.OPEN, savedInput.getStatus());
        assertNotNull(savedInput.getCreatedAt());
        assertNotNull(savedInput.getUpdatedAt());
        assertEquals(savedInput.getCreatedAt(), savedInput.getUpdatedAt());

        assertEquals(savedInput.getJobId(), response.getJobId());
        assertEquals("Persisted: Backend Engineer", response.getTitle());
        assertEquals(JobStatus.OPEN, response.getStatus());
        assertEquals(savedInput.getCreatedAt(), response.getCreatedAt());
        assertEquals(savedInput.getUpdatedAt(), response.getUpdatedAt());
    }

    @Test
    void createJobThrowsWhenCompanyDoesNotExist() {
        UUID companyId = UUID.randomUUID();
        CreateJobRequestDto request = validCreateRequest(companyId, UUID.randomUUID());

        when(companyRepository.existsById(companyId)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(
            ResourceNotFoundException.class,
            () -> jobService.createJob(request)
        );

        assertTrue(ex.getMessage().contains(companyId.toString()));
        verify(companyRepository).existsById(companyId);
        verifyNoInteractions(jobRepository);
    }

    @Test
    void getJobByIdReturnsMappedResponse() {
        UUID jobId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        Job job = existingJob(jobId, companyId, recruiterId, createdAt, createdAt);

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));

        JobResponseDto response = jobService.getJobById(jobId);

        assertEquals(jobId, response.getJobId());
        assertEquals(companyId, response.getCompanyId());
        assertEquals(recruiterId, response.getRecruiterId());
        assertEquals("Backend Engineer", response.getTitle());
        verify(jobRepository).findById(jobId);
    }

    @Test
    void getJobByIdThrowsWhenNotFound() {
        UUID jobId = UUID.randomUUID();
        when(jobRepository.findById(jobId)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
            ResourceNotFoundException.class,
            () -> jobService.getJobById(jobId)
        );

        assertTrue(ex.getMessage().contains(jobId.toString()));
    }

    @Test
    void updateJobUpdatesPermittedFieldsPreservesIdAndCreatedAtAndRefreshesUpdatedAt() {
        UUID jobId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now().minusDays(5);
        LocalDateTime previousUpdatedAt = LocalDateTime.now().minusDays(2);
        Job existing = existingJob(jobId, companyId, recruiterId, createdAt, previousUpdatedAt);

        UpdateJobRequestDto request = new UpdateJobRequestDto();
        request.setTitle("Senior Backend Engineer");
        request.setSalary("$140k-$160k");
        request.setRequiredSkills(List.of("Java", "Spring Boot", "Kafka"));

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(existing));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobResponseDto response = jobService.updateJob(jobId, request);

        assertEquals(jobId, response.getJobId());
        assertEquals(companyId, response.getCompanyId());
        assertEquals(recruiterId, response.getRecruiterId());
        assertEquals("Senior Backend Engineer", response.getTitle());
        assertEquals("$140k-$160k", response.getSalary());
        assertEquals("Remote", response.getLocation());
        assertEquals(List.of("Java", "Spring Boot", "Kafka"), response.getRequiredSkills());
        assertEquals(createdAt, response.getCreatedAt());
        assertTrue(response.getUpdatedAt().isAfter(previousUpdatedAt));
        verify(jobRepository).save(existing);
    }

    @Test
    void updateJobThrowsWhenNotFound() {
        UUID jobId = UUID.randomUUID();
        UpdateJobRequestDto request = new UpdateJobRequestDto();
        request.setTitle("Updated Title");

        when(jobRepository.findById(jobId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> jobService.updateJob(jobId, request));
        verify(jobRepository, never()).save(any());
    }

    @Test
    void deleteJobChecksExistenceAndDeletesOnlyRequestedId() {
        UUID jobId = UUID.randomUUID();
        when(jobRepository.existsById(jobId)).thenReturn(true);

        jobService.deleteJob(jobId);

        verify(jobRepository).existsById(jobId);
        verify(jobRepository).deleteById(jobId);
        verifyNoMoreInteractions(jobRepository);
    }

    @Test
    void deleteJobThrowsWhenNotFound() {
        UUID jobId = UUID.randomUUID();
        when(jobRepository.existsById(jobId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> jobService.deleteJob(jobId));
        verify(jobRepository).existsById(jobId);
        verify(jobRepository, never()).deleteById(any());
    }

    @Test
    void updateJobStatusChangesStatusPreservesTimestampsAndSaves() {
        UUID jobId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now().minusDays(3);
        LocalDateTime previousUpdatedAt = LocalDateTime.now().minusDays(1);
        Job existing = existingJob(jobId, UUID.randomUUID(), UUID.randomUUID(), createdAt, previousUpdatedAt);

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(existing));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobResponseDto response = jobService.updateJobStatus(jobId, JobStatus.CLOSED);

        assertEquals(jobId, response.getJobId());
        assertEquals(JobStatus.CLOSED, response.getStatus());
        assertEquals(createdAt, response.getCreatedAt());
        assertTrue(response.getUpdatedAt().isAfter(previousUpdatedAt));
        verify(jobRepository).save(existing);
    }

    @Test
    void updateJobStatusThrowsWhenNotFound() {
        UUID jobId = UUID.randomUUID();
        when(jobRepository.findById(jobId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> jobService.updateJobStatus(jobId, JobStatus.CANCELLED));
        verify(jobRepository, never()).save(any());
    }

    @Test
    void serviceMethodsValidateParametersAtBoundary() throws NoSuchMethodException {
        ExecutableValidator executableValidator = validator.forExecutables();

        Method getMethod = JobService.class.getMethod("getJobById", UUID.class);
        assertFalse(executableValidator.validateParameters(jobService, getMethod, new Object[]{null}).isEmpty());

        Method deleteMethod = JobService.class.getMethod("deleteJob", UUID.class);
        assertFalse(executableValidator.validateParameters(jobService, deleteMethod, new Object[]{null}).isEmpty());

        Method statusMethod = JobService.class.getMethod("updateJobStatus", UUID.class, JobStatus.class);
        assertFalse(executableValidator.validateParameters(jobService, statusMethod, new Object[]{UUID.randomUUID(), null}).isEmpty());

        Method updateMethod = JobService.class.getMethod("updateJob", UUID.class, UpdateJobRequestDto.class);
        UpdateJobRequestDto invalidUpdate = new UpdateJobRequestDto();
        invalidUpdate.setTitle("   ");
        Set<ConstraintViolation<JobService>> violations =
            executableValidator.validateParameters(jobService, updateMethod, new Object[]{UUID.randomUUID(), invalidUpdate});
        assertFalse(violations.isEmpty());
    }

    @Test
    void searchJobsAppliesPaginationSortingAndMapsPagedResponse() {
        UUID jobId = UUID.randomUUID();
        Job job = existingJob(jobId, UUID.randomUUID(), UUID.randomUUID(), LocalDateTime.now(), LocalDateTime.now());
        JobSearchCriteriaDto criteria = new JobSearchCriteriaDto();
        criteria.setStatus(JobStatus.OPEN);
        criteria.setJobType(JobType.FULL_TIME);
        criteria.setPage(1);
        criteria.setSize(5);
        criteria.setSortBy("title");
        criteria.setDirection(Sort.Direction.ASC);

        Pageable expectedPageable = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "title"));
        when(jobRepository.searchJobs(criteria, expectedPageable))
            .thenReturn(new PageImpl<>(List.of(job), expectedPageable, 6));

        PagedResponseDto<JobResponseDto> result = jobService.searchJobs(criteria);

        assertEquals(1, result.getContent().size());
        assertEquals(jobId, result.getContent().get(0).getJobId());
        assertEquals(1, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(6L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void searchJobsRejectsInvalidPaginationAndSortFields() {
        JobSearchCriteriaDto badPage = new JobSearchCriteriaDto();
        badPage.setPage(-1);
        assertThrows(InvalidRequestException.class, () -> jobService.searchJobs(badPage));

        JobSearchCriteriaDto badSizeLow = new JobSearchCriteriaDto();
        badSizeLow.setSize(0);
        assertThrows(InvalidRequestException.class, () -> jobService.searchJobs(badSizeLow));

        JobSearchCriteriaDto badSizeHigh = new JobSearchCriteriaDto();
        badSizeHigh.setSize(101);
        assertThrows(InvalidRequestException.class, () -> jobService.searchJobs(badSizeHigh));

        JobSearchCriteriaDto badSort = new JobSearchCriteriaDto();
        badSort.setSortBy("invalidField");
        assertThrows(InvalidRequestException.class, () -> jobService.searchJobs(badSort));

        verifyNoInteractions(jobRepository);
    }
}
