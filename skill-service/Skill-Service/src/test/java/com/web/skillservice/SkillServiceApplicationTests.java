package com.web.skillservice;

import com.web.skillservice.controller.HealthController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
class SkillServiceApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${spring.datasource.driver-class-name}")
    private String driverClassName;

    @Test
    void contextLoads() {
        assertEquals("Skill-Service", applicationName);
        assertEquals("jdbc:postgresql://localhost:5432/skill_db_test", datasourceUrl);
        assertEquals("org.postgresql.Driver", driverClassName);
        assertNotNull(applicationContext.getBean(DataSource.class));
        assertNotNull(applicationContext.getBean(HealthController.class));
    }

}
