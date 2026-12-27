package com.web.skillservice.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class HealthControllerTests {

    @Mock
    private DataSource dataSource;

    @Mock
    private Connection connection;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        HealthController controller = new HealthController(dataSource);
        ReflectionTestUtils.setField(controller, "applicationName", "Skill-Service");
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void healthReturns200WhenDatabaseConnectionIsValid() throws Exception {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);

        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.service").value("Skill-Service"))
            .andExpect(jsonPath("$.database").value("UP"))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()));

        verify(connection).close();
    }

    @Test
    void healthReturns503WhenDatabaseConnectionIsInvalid() throws Exception {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(false);

        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.status").value("DOWN"))
            .andExpect(jsonPath("$.service").value("Skill-Service"))
            .andExpect(jsonPath("$.database").value("DOWN"))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()));

        verify(connection).close();
    }

    @Test
    void healthReturns503WithoutLeakingDetailsWhenConnectionThrows() throws Exception {
        when(dataSource.getConnection()).thenThrow(new SQLException("Connection refused: secret-host:5432"));

        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.status").value("DOWN"))
            .andExpect(jsonPath("$.service").value("Skill-Service"))
            .andExpect(jsonPath("$.database").value("DOWN"))
            .andExpect(jsonPath("$.database").value(not(containsString("secret"))))
            .andExpect(jsonPath("$.timestamp").value(notNullValue()));
    }
}
