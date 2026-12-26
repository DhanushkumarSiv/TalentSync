package com.web.jobservice;

import com.mongodb.MongoClientSettings;
import com.web.jobservice.controller.CompanyController;
import com.web.jobservice.controller.JobController;
import com.web.jobservice.exception.GlobalExceptionHandler;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.mapper.EntityToDtoImpl;
import com.web.jobservice.repository.CompanyRepository;
import com.web.jobservice.repository.JobRepository;
import com.web.jobservice.service.CompanyService;
import com.web.jobservice.service.JobService;
import org.bson.UuidRepresentation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.mongodb.autoconfigure.StandardMongoClientSettingsBuilderCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
class JobServiceApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Value("${spring.mongodb.database}")
    private String mongoDatabase;

    @Test
    void contextLoadsWithTestDatabaseAndAllCoreBeans() {
        assertEquals("job-db-test", mongoDatabase);

        assertNotNull(applicationContext.getBean(JobController.class));
        assertNotNull(applicationContext.getBean(CompanyController.class));
        assertNotNull(applicationContext.getBean(JobService.class));
        assertNotNull(applicationContext.getBean(CompanyService.class));
        assertNotNull(applicationContext.getBean(GlobalExceptionHandler.class));
        assertNotNull(applicationContext.getBean(JobRepository.class));
        assertNotNull(applicationContext.getBean(CompanyRepository.class));

        EntityToDto mapper = applicationContext.getBean(EntityToDto.class);
        assertInstanceOf(EntityToDtoImpl.class, mapper);

        StandardMongoClientSettingsBuilderCustomizer customizer =
            applicationContext.getBean(StandardMongoClientSettingsBuilderCustomizer.class);
        MongoClientSettings.Builder settingsBuilder = MongoClientSettings.builder();
        customizer.customize(settingsBuilder);
        assertEquals(UuidRepresentation.STANDARD, settingsBuilder.build().getUuidRepresentation());
    }
}
