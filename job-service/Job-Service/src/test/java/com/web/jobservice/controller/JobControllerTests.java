package com.web.jobservice.controller;

import com.web.jobservice.dto.CreateJobRequestDto;
import com.web.jobservice.dto.JobResponseDto;
import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.dto.PagedResponseDto;
import com.web.jobservice.dto.UpdateJobRequestDto;
import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import com.web.jobservice.exception.GlobalExceptionHandler;
import com.web.jobservice.exception.InvalidRequestException;
import com.web.jobservice.exception.ResourceNotFoundException;
import com.web.jobservice.service.JobService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class JobControllerTests {

    @Mock
    private JobService jobService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new JobController(jobService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private JobResponseDto sampleResponse(UUID jobId, UUID companyId, UUID recruiterId, JobStatus status) {
        JobResponseDto dto = new JobResponseDto();
        dto.setJobId(jobId);
        dto.setCompanyId(companyId);
        dto.setRecruiterId(recruiterId);
        dto.setTitle("Backend Engineer");
        dto.setDescription("Build scalable Spring Boot microservices.");
        dto.setJobType(JobType.FULL_TIME);
        dto.setLocation("Remote");
        dto.setSalary("$120k-$140k");
        dto.setStatus(status);
        dto.setRequiredSkills(List.of("Java", "Spring Boot", "MongoDB"));
        dto.setCreatedAt(LocalDateTime.now());
        dto.setUpdatedAt(LocalDateTime.now());
        return dto;
    }

    @Test
    void createJobReturns201WithLocationHeader() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();

        when(jobService.createJob(any(CreateJobRequestDto.class)))
            .thenReturn(sampleResponse(jobId, companyId, recruiterId, JobStatus.OPEN));

        String payload = """
            {
              "companyId": "%s",
              "recruiterId": "%s",
              "title": "Backend Engineer",
              "description": "Build scalable Spring Boot microservices.",
              "jobType": "FULL_TIME",
              "location": "Remote",
              "salary": "$120k-$140k",
              "requiredSkills": ["Java", "Spring Boot", "MongoDB"]
            }
            """.formatted(companyId, recruiterId);

        mockMvc.perform(post("/api/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/v1/jobs/" + jobId)))
            .andExpect(jsonPath("$.jobId").value(jobId.toString()))
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andExpect(jsonPath("$.title").value("Backend Engineer"));
    }

    @Test
    void createJobWithInvalidPayloadReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value(containsString("title")))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/api/v1/jobs"));

        verifyNoInteractions(jobService);
    }

    @Test
    void createJobWithMissingCompanyReturns404() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();

        when(jobService.createJob(any(CreateJobRequestDto.class)))
            .thenThrow(new ResourceNotFoundException("Company not found with id: " + companyId));

        String payload = """
            {
              "companyId": "%s",
              "recruiterId": "%s",
              "title": "Backend Engineer",
              "description": "Build scalable Spring Boot microservices.",
              "jobType": "FULL_TIME",
              "location": "Remote",
              "requiredSkills": ["Java"]
            }
            """.formatted(companyId, recruiterId);

        mockMvc.perform(post("/api/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value(containsString(companyId.toString())));
    }

    @Test
    void getJobByIdReturns200Or404Or400OnInvalidUuid() throws Exception {
        UUID jobId = UUID.randomUUID();
        when(jobService.getJobById(jobId))
            .thenReturn(sampleResponse(jobId, UUID.randomUUID(), UUID.randomUUID(), JobStatus.OPEN));

        mockMvc.perform(get("/api/v1/jobs/{jobId}", jobId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value(jobId.toString()));

        UUID missingId = UUID.randomUUID();
        when(jobService.getJobById(missingId))
            .thenThrow(new ResourceNotFoundException("Job not found with id: " + missingId));

        mockMvc.perform(get("/api/v1/jobs/{jobId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/jobs/invalid-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateJobReturns200AndRejectsInvalidBody() throws Exception {
        UUID jobId = UUID.randomUUID();
        when(jobService.updateJob(eq(jobId), any(UpdateJobRequestDto.class)))
            .thenReturn(sampleResponse(jobId, UUID.randomUUID(), UUID.randomUUID(), JobStatus.OPEN));

        mockMvc.perform(put("/api/v1/jobs/{jobId}", jobId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "title": "Senior Backend Engineer" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value(jobId.toString()));

        mockMvc.perform(put("/api/v1/jobs/{jobId}", jobId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "title": "   " }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deleteJobReturns204Or404() throws Exception {
        UUID jobId = UUID.randomUUID();
        doNothing().when(jobService).deleteJob(jobId);

        mockMvc.perform(delete("/api/v1/jobs/{jobId}", jobId))
            .andExpect(status().isNoContent());
        verify(jobService).deleteJob(jobId);

        UUID missingId = UUID.randomUUID();
        doThrow(new ResourceNotFoundException("Job not found with id: " + missingId))
            .when(jobService).deleteJob(missingId);

        mockMvc.perform(delete("/api/v1/jobs/{jobId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateJobStatusReturns200AndValidatesEnum() throws Exception {
        UUID jobId = UUID.randomUUID();
        when(jobService.updateJobStatus(jobId, JobStatus.CLOSED))
            .thenReturn(sampleResponse(jobId, UUID.randomUUID(), UUID.randomUUID(), JobStatus.CLOSED));

        mockMvc.perform(patch("/api/v1/jobs/{jobId}/status", jobId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "status": "CLOSED" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(patch("/api/v1/jobs/{jobId}/status", jobId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(patch("/api/v1/jobs/{jobId}/status", jobId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "status": "INVALID_STATUS" }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void searchJobsBindsAllFiltersAndReturnsPagedResponse() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();

        PagedResponseDto<JobResponseDto> paged = new PagedResponseDto<>(
            List.of(sampleResponse(jobId, companyId, recruiterId, JobStatus.OPEN)),
            1, 5, 6L, 2, false, true
        );
        when(jobService.searchJobs(any(JobSearchCriteriaDto.class))).thenReturn(paged);

        mockMvc.perform(get("/api/v1/jobs")
                .param("companyId", companyId.toString())
                .param("recruiterId", recruiterId.toString())
                .param("status", "OPEN")
                .param("jobType", "FULL_TIME")
                .param("location", "Remote")
                .param("search", "Java")
                .param("skills", "Java", "MongoDB")
                .param("page", "1")
                .param("size", "5")
                .param("sortBy", "title")
                .param("direction", "ASC"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].jobId").value(jobId.toString()))
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(5))
            .andExpect(jsonPath("$.totalElements").value(6))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.first").value(false))
            .andExpect(jsonPath("$.last").value(true));

        ArgumentCaptor<JobSearchCriteriaDto> captor = ArgumentCaptor.forClass(JobSearchCriteriaDto.class);
        verify(jobService).searchJobs(captor.capture());
        JobSearchCriteriaDto captured = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals(companyId, captured.getCompanyId());
        org.junit.jupiter.api.Assertions.assertEquals(recruiterId, captured.getRecruiterId());
        org.junit.jupiter.api.Assertions.assertEquals(JobStatus.OPEN, captured.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(JobType.FULL_TIME, captured.getJobType());
        org.junit.jupiter.api.Assertions.assertEquals("Remote", captured.getLocation());
        org.junit.jupiter.api.Assertions.assertEquals("Java", captured.getSearch());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Java", "MongoDB"), captured.getSkills());
        org.junit.jupiter.api.Assertions.assertEquals(Sort.Direction.ASC, captured.getDirection());
    }

    @Test
    void searchJobsReturns400ForInvalidSortOrQueryEnum() throws Exception {
        when(jobService.searchJobs(any(JobSearchCriteriaDto.class)))
            .thenThrow(new InvalidRequestException("Invalid sortBy field 'secret'"));

        mockMvc.perform(get("/api/v1/jobs").param("sortBy", "secret"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/jobs").param("status", "UNKNOWN"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }
}
