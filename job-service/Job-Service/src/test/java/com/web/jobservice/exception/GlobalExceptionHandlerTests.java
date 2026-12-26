package com.web.jobservice.exception;

import com.web.jobservice.dto.CreateJobRequestDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    private MockMvc mockMvc;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestExceptionController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    void handlesResourceNotFoundWith404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"))
            .andExpect(jsonPath("$.message").value("Job not found with id: 123"))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/not-found"));
    }

    @Test
    void handlesInvalidRequestWith400() throws Exception {
        mockMvc.perform(get("/test/invalid-request"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value("Invalid job status transition"))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/invalid-request"));
    }

    @Test
    void handlesResourceConflictWith409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").value("Job already exists"))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/conflict"));
    }

    @Test
    void handlesDuplicateKeyWith409WithoutLeakingInternals() throws Exception {
        mockMvc.perform(get("/test/duplicate-key"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").value("A resource with the same unique identifier already exists."))
            .andExpect(jsonPath("$.message").value(not(containsString("E11000"))))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/duplicate-key"));
    }

    @Test
    void handlesMethodArgumentNotValidWith400() throws Exception {
        mockMvc.perform(post("/test/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value(containsString("companyId")))
            .andExpect(jsonPath("$.message").value(containsString("title")))
            .andExpect(jsonPath("$.message").value(containsString("requiredSkills")))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/validate"));
    }

    @Test
    void handlesConstraintViolationWith400() throws Exception {
        mockMvc.perform(get("/test/constraint-violation"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value(containsString("title")))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/constraint-violation"));
    }

    @Test
    void handlesMalformedJsonWith400() throws Exception {
        mockMvc.perform(post("/test/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not-valid-json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value("Malformed request body or invalid field value."))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/validate"));
    }

    @Test
    void handlesTypeMismatchWith400() throws Exception {
        mockMvc.perform(get("/test/items/not-a-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value("Invalid value 'not-a-uuid' for parameter 'id'."))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/items/not-a-uuid"));
    }

    @Test
    void handlesUnexpectedExceptionWith500WithoutLeakingStackTraceOrInternalMessage() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.error").value("Internal Server Error"))
            .andExpect(jsonPath("$.message").value("An unexpected error occurred. Please try again later."))
            .andExpect(jsonPath("$.message").value(not(containsString("secret"))))
            .andExpect(jsonPath("$.message").value(not(containsString("Exception"))))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/test/unexpected"));
    }

    @RestController
    @RequestMapping("/test")
    static class TestExceptionController {

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Job not found with id: 123");
        }

        @GetMapping("/invalid-request")
        void invalidRequest() {
            throw new InvalidRequestException("Invalid job status transition");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ResourceConflictException("Job already exists");
        }

        @GetMapping("/duplicate-key")
        void duplicateKey() {
            throw new DuplicateKeyException("E11000 duplicate key error collection: job-db.jobs");
        }

        @PostMapping("/validate")
        void validate(@Valid @RequestBody CreateJobRequestDto request) {
        }

        @GetMapping("/constraint-violation")
        void constraintViolation() {
            Set<ConstraintViolation<CreateJobRequestDto>> violations = validator.validate(new CreateJobRequestDto());
            throw new ConstraintViolationException(violations);
        }

        @GetMapping("/items/{id}")
        String getById(@PathVariable UUID id) {
            return id.toString();
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("Internal secret database failure");
        }
    }
}
