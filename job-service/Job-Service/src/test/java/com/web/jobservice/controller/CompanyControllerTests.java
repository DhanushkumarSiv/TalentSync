package com.web.jobservice.controller;

import com.web.jobservice.dto.CompanyResponseDto;
import com.web.jobservice.dto.CreateCompanyRequestDto;
import com.web.jobservice.dto.UpdateCompanyRequestDto;
import com.web.jobservice.exception.GlobalExceptionHandler;
import com.web.jobservice.exception.ResourceConflictException;
import com.web.jobservice.exception.ResourceNotFoundException;
import com.web.jobservice.service.CompanyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CompanyControllerTests {

    @Mock
    private CompanyService companyService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CompanyController(companyService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private CompanyResponseDto sampleResponse(UUID companyId) {
        CompanyResponseDto dto = new CompanyResponseDto();
        dto.setCompanyId(companyId);
        dto.setCompanyName("Acme Labs");
        dto.setAddress("123 Innovation Way, Bengaluru");
        dto.setWebsite("https://acmelabs.example.com");
        dto.setCreatedAt(LocalDateTime.now());
        dto.setUpdatedAt(LocalDateTime.now());
        return dto;
    }

    @Test
    void createCompanyReturns201WithLocationHeader() throws Exception {
        UUID companyId = UUID.randomUUID();
        when(companyService.createCompany(any(CreateCompanyRequestDto.class)))
            .thenReturn(sampleResponse(companyId));

        String payload = """
            {
              "companyName": "Acme Labs",
              "address": "123 Innovation Way, Bengaluru",
              "website": "https://acmelabs.example.com"
            }
            """;

        mockMvc.perform(post("/api/v1/companies")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/v1/companies/" + companyId)))
            .andExpect(jsonPath("$.companyId").value(companyId.toString()))
            .andExpect(jsonPath("$.companyName").value("Acme Labs"));
    }

    @Test
    void createCompanyWithInvalidPayloadReturns400() throws Exception {
        String payload = """
            {
              "companyName": "",
              "address": "",
              "website": "ftp://invalid.example.com"
            }
            """;

        mockMvc.perform(post("/api/v1/companies")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.message").value(containsString("companyName")))
            .andExpect(jsonPath("$.message").value(containsString("address")))
            .andExpect(jsonPath("$.message").value(containsString("website")))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/api/v1/companies"));

        verifyNoInteractions(companyService);
    }

    @Test
    void getCompanyByIdReturns200Or404() throws Exception {
        UUID companyId = UUID.randomUUID();
        when(companyService.getCompanyById(companyId)).thenReturn(sampleResponse(companyId));

        mockMvc.perform(get("/api/v1/companies/{companyId}", companyId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.companyId").value(companyId.toString()));

        UUID missingId = UUID.randomUUID();
        when(companyService.getCompanyById(missingId))
            .thenThrow(new ResourceNotFoundException("Company not found with id: " + missingId));

        mockMvc.perform(get("/api/v1/companies/{companyId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateCompanyReturns200AndRejectsInvalidBody() throws Exception {
        UUID companyId = UUID.randomUUID();
        when(companyService.updateCompany(eq(companyId), any(UpdateCompanyRequestDto.class)))
            .thenReturn(sampleResponse(companyId));

        mockMvc.perform(put("/api/v1/companies/{companyId}", companyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "companyName": "Acme Global" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.companyId").value(companyId.toString()));

        mockMvc.perform(put("/api/v1/companies/{companyId}", companyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "website": "not-a-url" }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deleteCompanyReturns204Or404Or409Conflict() throws Exception {
        UUID companyId = UUID.randomUUID();
        doNothing().when(companyService).deleteCompany(companyId);

        mockMvc.perform(delete("/api/v1/companies/{companyId}", companyId))
            .andExpect(status().isNoContent());
        verify(companyService).deleteCompany(companyId);

        UUID missingId = UUID.randomUUID();
        doThrow(new ResourceNotFoundException("Company not found with id: " + missingId))
            .when(companyService).deleteCompany(missingId);

        mockMvc.perform(delete("/api/v1/companies/{companyId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        UUID referencedId = UUID.randomUUID();
        doThrow(new ResourceConflictException(
            "Cannot delete company with id: " + referencedId + " because jobs still reference it."
        )).when(companyService).deleteCompany(referencedId);

        mockMvc.perform(delete("/api/v1/companies/{companyId}", referencedId))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").value(containsString(referencedId.toString())))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()))
            .andExpect(jsonPath("$.path").value("/api/v1/companies/" + referencedId));
    }
}
