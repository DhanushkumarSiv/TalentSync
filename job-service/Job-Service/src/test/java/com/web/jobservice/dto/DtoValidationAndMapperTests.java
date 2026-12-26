package com.web.jobservice.dto;

import com.web.jobservice.controller.JobController;
import com.web.jobservice.entity.Job;
import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.mapper.EntityToDtoImpl;
import com.web.jobservice.service.JobService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.executable.ExecutableValidator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.validation.annotation.Validated;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtoValidationAndMapperTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;
    private final EntityToDto mapper = new EntityToDtoImpl();

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        validatorFactory.close();
    }

    private CreateJobRequestDto validCreateRequest() {
        CreateJobRequestDto dto = new CreateJobRequestDto();
        dto.setCompanyId(UUID.randomUUID());
        dto.setRecruiterId(UUID.randomUUID());
        dto.setTitle("Senior Java Engineer");
        dto.setDescription("Design and build event-driven TalentSync microservices.");
        dto.setJobType(JobType.FULL_TIME);
        dto.setLocation("Remote");
        dto.setSalary("$120k-$140k");
        dto.setRequiredSkills(List.of("Java", "Spring Boot", "MongoDB"));
        return dto;
    }

    @Test
    void validCreateRequestPassesValidation() {
        Set<ConstraintViolation<CreateJobRequestDto>> violations = validator.validate(validCreateRequest());
        assertTrue(violations.isEmpty(), () -> "Unexpected violations: " + violations);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "$120k-$140k",
        "100000 - 120000 USD",
        "80/hour",
        "150,000",
        "€60k to €75k/year",
        "₹18,00,000/yr"
    })
    void validSalaryFormatsPassValidation(String salary) {
        CreateJobRequestDto dto = validCreateRequest();
        dto.setSalary(salary);
        assertTrue(validator.validate(dto).isEmpty());
    }

    @Test
    void nullSalaryIsAllowed() {
        CreateJobRequestDto dto = validCreateRequest();
        dto.setSalary(null);
        assertTrue(validator.validate(dto).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "negotiable!!!",
        "-50000",
        "abc"
    })
    void invalidSalaryFormatsFailValidation(String salary) {
        CreateJobRequestDto dto = validCreateRequest();
        dto.setSalary(salary);
        Set<String> invalidFields = violationPaths(validator.validate(dto));
        assertTrue(invalidFields.contains("salary"));
    }

    @Test
    void missingAndInvalidCreateRequestFieldsFailValidation() {
        CreateJobRequestDto dto = new CreateJobRequestDto();
        dto.setTitle("ab");
        dto.setDescription("too short");
        dto.setLocation(" ");
        dto.setRequiredSkills(List.of());

        Set<String> invalidFields = violationPaths(validator.validate(dto));
        assertTrue(invalidFields.containsAll(List.of(
            "companyId",
            "recruiterId",
            "title",
            "description",
            "jobType",
            "location",
            "requiredSkills"
        )));
    }

    @Test
    void blankSkillAndTooManySkillsFailValidation() {
        CreateJobRequestDto blankSkill = validCreateRequest();
        blankSkill.setRequiredSkills(List.of("Java", "  "));
        assertTrue(violationPaths(validator.validate(blankSkill)).stream().anyMatch(p -> p.startsWith("requiredSkills")));

        CreateJobRequestDto tooMany = validCreateRequest();
        List<String> skills = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            skills.add("Skill-" + i);
        }
        tooMany.setRequiredSkills(skills);
        assertTrue(violationPaths(validator.validate(tooMany)).contains("requiredSkills"));
    }

    @Test
    void createRequestDoesNotExposeServerControlledFields() {
        assertThrows(NoSuchFieldException.class, () -> CreateJobRequestDto.class.getDeclaredField("status"));
        assertThrows(NoSuchFieldException.class, () -> CreateJobRequestDto.class.getDeclaredField("createdAt"));
        assertThrows(NoSuchFieldException.class, () -> CreateJobRequestDto.class.getDeclaredField("updatedAt"));
    }

    @Test
    void updateRequestAllowsPartialNullsAndRejectsInvalidNonNulls() {
        UpdateJobRequestDto empty = new UpdateJobRequestDto();
        assertTrue(validator.validate(empty).isEmpty());

        UpdateJobRequestDto invalid = new UpdateJobRequestDto();
        invalid.setTitle("   ");
        invalid.setDescription("short");
        invalid.setLocation(" ");
        invalid.setSalary("invalid");
        invalid.setRequiredSkills(List.of());

        Set<String> invalidFields = violationPaths(validator.validate(invalid));
        assertTrue(invalidFields.containsAll(List.of("title", "description", "location", "salary", "requiredSkills")));
    }

    @Test
    void mapStructToEntitySetsDefaultsAndIgnoresServerControlledFields() {
        CreateJobRequestDto request = validCreateRequest();
        Job job = mapper.toEntity(request);

        assertNotNull(job.getJobId());
        assertEquals(request.getCompanyId(), job.getCompanyId());
        assertEquals(request.getRecruiterId(), job.getRecruiterId());
        assertEquals(request.getTitle(), job.getTitle());
        assertEquals(request.getDescription(), job.getDescription());
        assertEquals(request.getJobType(), job.getJobType());
        assertEquals(request.getLocation(), job.getLocation());
        assertEquals(request.getSalary(), job.getSalary());
        assertEquals(JobStatus.OPEN, job.getStatus());
        assertEquals(request.getRequiredSkills(), job.getRequiredSkills());
        assertNotSame(request.getRequiredSkills(), job.getRequiredSkills());
        assertNull(job.getCreatedAt());
        assertNull(job.getUpdatedAt());
    }

    @Test
    void mapStructToResponseMapsAllJobFields() {
        Job job = mapper.toEntity(validCreateRequest());
        LocalDateTime now = LocalDateTime.now();
        job.setCreatedAt(now);
        job.setUpdatedAt(now);

        JobResponseDto response = mapper.toResponse(job);

        assertEquals(job.getJobId(), response.getJobId());
        assertEquals(job.getCompanyId(), response.getCompanyId());
        assertEquals(job.getRecruiterId(), response.getRecruiterId());
        assertEquals(job.getTitle(), response.getTitle());
        assertEquals(job.getDescription(), response.getDescription());
        assertEquals(job.getJobType(), response.getJobType());
        assertEquals(job.getLocation(), response.getLocation());
        assertEquals(job.getSalary(), response.getSalary());
        assertEquals(job.getStatus(), response.getStatus());
        assertEquals(job.getRequiredSkills(), response.getRequiredSkills());
        assertEquals(now, response.getCreatedAt());
        assertEquals(now, response.getUpdatedAt());
    }

    @Test
    void mapStructUpdateEntityIgnoresNullsAndPreservesImmutableFields() {
        Job existing = mapper.toEntity(validCreateRequest());
        UUID originalJobId = existing.getJobId();
        UUID originalCompanyId = existing.getCompanyId();
        UUID originalRecruiterId = existing.getRecruiterId();
        LocalDateTime createdAt = LocalDateTime.now().minusDays(2);
        LocalDateTime updatedAt = LocalDateTime.now().minusDays(1);
        existing.setCreatedAt(createdAt);
        existing.setUpdatedAt(updatedAt);

        UpdateJobRequestDto update = new UpdateJobRequestDto();
        update.setTitle("Staff Java Engineer");
        update.setStatus(JobStatus.CLOSED);

        mapper.updateEntityFromDto(update, existing);

        assertEquals(originalJobId, existing.getJobId());
        assertEquals(originalCompanyId, existing.getCompanyId());
        assertEquals(originalRecruiterId, existing.getRecruiterId());
        assertEquals(createdAt, existing.getCreatedAt());
        assertEquals(updatedAt, existing.getUpdatedAt());
        assertEquals("Staff Java Engineer", existing.getTitle());
        assertEquals(JobStatus.CLOSED, existing.getStatus());
        assertEquals("Design and build event-driven TalentSync microservices.", existing.getDescription());
        assertEquals(JobType.FULL_TIME, existing.getJobType());
        assertEquals("Remote", existing.getLocation());
        assertEquals("$120k-$140k", existing.getSalary());
        assertEquals(List.of("Java", "Spring Boot", "MongoDB"), existing.getRequiredSkills());
    }

    @Test
    void controllerAndServiceBoundariesConfigureValidation() throws NoSuchMethodException {
        assertNotNull(JobService.class.getAnnotation(Validated.class));

        Method serviceMethod = JobService.class.getMethod("createJob", CreateJobRequestDto.class);
        Parameter serviceParam = serviceMethod.getParameters()[0];
        assertNotNull(serviceParam.getAnnotation(Valid.class));
        assertNotNull(serviceParam.getAnnotation(NotNull.class));

        Method controllerMethod = JobController.class.getMethod("createJob", CreateJobRequestDto.class);
        Parameter controllerParam = controllerMethod.getParameters()[0];
        assertNotNull(controllerParam.getAnnotation(Valid.class));

        JobService service = new JobService(null, null, mapper);
        ExecutableValidator executableValidator = validator.forExecutables();
        Set<ConstraintViolation<JobService>> nullViolations =
            executableValidator.validateParameters(service, serviceMethod, new Object[]{null});
        assertFalse(nullViolations.isEmpty());

        Set<ConstraintViolation<JobService>> invalidDtoViolations =
            executableValidator.validateParameters(service, serviceMethod, new Object[]{new CreateJobRequestDto()});
        assertFalse(invalidDtoViolations.isEmpty());
    }

    private <T> Set<String> violationPaths(Set<ConstraintViolation<T>> violations) {
        return violations.stream()
            .map(v -> v.getPropertyPath().toString())
            .collect(Collectors.toSet());
    }
}
