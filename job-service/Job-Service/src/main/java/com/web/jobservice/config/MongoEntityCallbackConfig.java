package com.web.jobservice.config;

import com.web.jobservice.entity.Company;
import com.web.jobservice.entity.Job;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;

import java.time.LocalDateTime;
import java.util.UUID;

@Configuration
public class MongoEntityCallbackConfig {

    @Bean
    public BeforeConvertCallback<Company> companyBeforeConvertCallback() {
        return (company, collection) -> {
            if (company.getCompanyId() == null) {
                company.setCompanyId(UUID.randomUUID());
            }
            LocalDateTime now = LocalDateTime.now();
            if (company.getCreatedAt() == null) {
                company.setCreatedAt(now);
            }
            company.setUpdatedAt(now);
            return company;
        };
    }

    @Bean
    public BeforeConvertCallback<Job> jobBeforeConvertCallback() {
        return (job, collection) -> {
            if (job.getJobId() == null) {
                job.setJobId(UUID.randomUUID());
            }
            LocalDateTime now = LocalDateTime.now();
            if (job.getCreatedAt() == null) {
                job.setCreatedAt(now);
            }
            job.setUpdatedAt(now);
            return job;
        };
    }
}
