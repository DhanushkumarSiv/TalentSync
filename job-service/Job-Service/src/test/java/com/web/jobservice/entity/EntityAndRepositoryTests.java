package com.web.jobservice.entity;

import com.web.jobservice.config.MongoEntityCallbackConfig;
import com.web.jobservice.dto.JobResponseDto;
import com.web.jobservice.mapper.EntityToDto;
import com.web.jobservice.mapper.EntityToDtoImpl;
import com.web.jobservice.repository.CompanyRepository;
import com.web.jobservice.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.convert.DbRefResolver;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityAndRepositoryTests {

    private final MongoEntityCallbackConfig callbackConfig = new MongoEntityCallbackConfig();

    @Test
    void companyGetsUniqueUuidOnCreation() {
        Company first = new Company();
        Company second = new Company();

        assertNotNull(first.getCompanyId());
        assertNotNull(second.getCompanyId());
        assertNotEquals(first.getCompanyId(), second.getCompanyId());
    }

    @Test
    void jobGetsUniqueUuidOnCreation() {
        Job first = new Job();
        Job second = new Job();

        assertNotNull(first.getJobId());
        assertNotNull(second.getJobId());
        assertNotEquals(first.getJobId(), second.getJobId());
    }

    @Test
    void companyBeforeConvertAssignsMissingIdAndMaintainsTimestamps() {
        BeforeConvertCallback<Company> callback = callbackConfig.companyBeforeConvertCallback();
        Company company = new Company();
        company.setCompanyId(null);

        Company firstSave = callback.onBeforeConvert(company, "companies");
        assertNotNull(firstSave.getCompanyId());
        assertNotNull(firstSave.getCreatedAt());
        assertNotNull(firstSave.getUpdatedAt());

        UUID assignedId = firstSave.getCompanyId();
        LocalDateTime createdAt = firstSave.getCreatedAt();

        Company secondSave = callback.onBeforeConvert(firstSave, "companies");
        assertEquals(assignedId, secondSave.getCompanyId());
        assertEquals(createdAt, secondSave.getCreatedAt());
        assertTrue(!secondSave.getUpdatedAt().isBefore(createdAt));
    }

    @Test
    void jobBeforeConvertAssignsMissingIdAndMaintainsTimestamps() {
        BeforeConvertCallback<Job> callback = callbackConfig.jobBeforeConvertCallback();
        Job job = new Job();
        job.setJobId(null);

        Job firstSave = callback.onBeforeConvert(job, "jobs");
        assertNotNull(firstSave.getJobId());
        assertNotNull(firstSave.getCreatedAt());
        assertNotNull(firstSave.getUpdatedAt());

        UUID assignedId = firstSave.getJobId();
        LocalDateTime createdAt = firstSave.getCreatedAt();

        Job secondSave = callback.onBeforeConvert(firstSave, "jobs");
        assertEquals(assignedId, secondSave.getJobId());
        assertEquals(createdAt, secondSave.getCreatedAt());
        assertTrue(!secondSave.getUpdatedAt().isBefore(createdAt));
    }

    @Test
    void repositoriesDeclareCorrectEntityAndJavaUtilUuidTypes() throws NoSuchMethodException {
        assertMongoRepositoryTypes(CompanyRepository.class, Company.class, UUID.class);
        assertMongoRepositoryTypes(JobRepository.class, Job.class, UUID.class);

        assertNotNull(CompanyRepository.class.getMethod("findById", Object.class));
        assertNotNull(JobRepository.class.getMethod("findById", Object.class));
        assertNotNull(CompanyRepository.class.getMethod("existsById", Object.class));
        assertNotNull(JobRepository.class.getMethod("existsById", Object.class));
        assertNotNull(CompanyRepository.class.getMethod("deleteById", Object.class));
        assertNotNull(JobRepository.class.getMethod("deleteById", Object.class));
    }

    @Test
    void documentCollectionsAndJobIndexesAreConfigured() throws NoSuchFieldException {
        Document companyDoc = Company.class.getAnnotation(Document.class);
        Document jobDoc = Job.class.getAnnotation(Document.class);

        assertNotNull(companyDoc);
        assertNotNull(jobDoc);
        assertEquals("companies", companyDoc.collection());
        assertEquals("jobs", jobDoc.collection());

        for (String indexedField : List.of("companyId", "recruiterId", "jobType", "location", "status", "requiredSkills", "createdAt")) {
            Field field = Job.class.getDeclaredField(indexedField);
            assertNotNull(field.getAnnotation(Indexed.class), () -> "Expected @Indexed on Job." + indexedField);
        }

        Field recruiterField = Job.class.getDeclaredField("recruiterId");
        assertSame(UUID.class, recruiterField.getType());
    }

    @Test
    void mapStructMapsJobWithRequiredSkillsToResponseDto() {
        EntityToDto mapper = new EntityToDtoImpl();

        Job job = new Job();
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        job.setCompanyId(companyId);
        job.setRecruiterId(recruiterId);
        job.setTitle("Backend Engineer");
        job.setDescription("Build microservices");
        job.setJobType(JobType.FULL_TIME);
        job.setLocation("Remote");
        job.setSalary("$120k-$140k");
        job.setStatus(JobStatus.OPEN);
        job.setRequiredSkills(List.of("Java", "Spring Boot", "MongoDB"));
        job.setCreatedAt(now);
        job.setUpdatedAt(now);

        JobResponseDto response = mapper.toResponse(job);

        assertEquals(job.getJobId(), response.getJobId());
        assertEquals(companyId, response.getCompanyId());
        assertEquals(recruiterId, response.getRecruiterId());
        assertEquals("Backend Engineer", response.getTitle());
        assertEquals(JobType.FULL_TIME, response.getJobType());
        assertEquals(JobStatus.OPEN, response.getStatus());
        assertEquals(List.of("Java", "Spring Boot", "MongoDB"), response.getRequiredSkills());
        assertEquals(now, response.getCreatedAt());
        assertEquals(now, response.getUpdatedAt());
    }

    @Test
    void enumsContainExpectedValuesAndRoundTrip() {
        assertEquals(List.of(JobStatus.OPEN, JobStatus.CLOSED, JobStatus.CANCELLED), List.of(JobStatus.values()));
        assertEquals(JobStatus.OPEN, JobStatus.valueOf("OPEN"));
        assertEquals(JobStatus.CLOSED, JobStatus.valueOf("CLOSED"));
        assertEquals(JobStatus.CANCELLED, JobStatus.valueOf("CANCELLED"));

        assertEquals(
            List.of(JobType.FULL_TIME, JobType.HYBRID, JobType.REMOTE, JobType.ON_SITE),
            List.of(JobType.values())
        );
        assertEquals(JobType.FULL_TIME, JobType.valueOf("FULL_TIME"));
        assertEquals(JobType.REMOTE, JobType.valueOf("REMOTE"));
    }

    @Test
    void mongoConverterMapsCompanyAndJobDocumentsRoundTrip() {
        MongoCustomConversions conversions = new MongoCustomConversions(List.of());
        MongoMappingContext mappingContext = new MongoMappingContext();
        mappingContext.setSimpleTypeHolder(conversions.getSimpleTypeHolder());
        mappingContext.afterPropertiesSet();
        DbRefResolver dbRefResolver = NoOpDbRefResolver.INSTANCE;
        MappingMongoConverter converter = new MappingMongoConverter(dbRefResolver, mappingContext);
        converter.setCustomConversions(conversions);
        converter.afterPropertiesSet();

        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 26, 10, 0, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 12, 26, 11, 30, 0);

        Company company = new Company();
        company.setCompanyName("Acme Labs");
        company.setAddress("Bengaluru");
        company.setWebsite("https://acmelabs.example.com");
        company.setCreatedAt(createdAt);
        company.setUpdatedAt(updatedAt);

        org.bson.Document companyDoc = new org.bson.Document();
        converter.write(company, companyDoc);
        assertEquals(company.getCompanyId(), companyDoc.get("_id"));
        assertEquals("Acme Labs", companyDoc.getString("companyName"));

        Company readCompany = converter.read(Company.class, companyDoc);
        assertEquals(company.getCompanyId(), readCompany.getCompanyId());
        assertEquals(company.getCompanyName(), readCompany.getCompanyName());
        assertEquals(company.getAddress(), readCompany.getAddress());
        assertEquals(company.getWebsite(), readCompany.getWebsite());
        assertEquals(createdAt, readCompany.getCreatedAt());
        assertEquals(updatedAt, readCompany.getUpdatedAt());

        Job job = new Job();
        UUID recruiterId = UUID.randomUUID();
        job.setCompanyId(company.getCompanyId());
        job.setRecruiterId(recruiterId);
        job.setTitle("Platform Engineer");
        job.setDescription("Own distributed hiring services.");
        job.setJobType(JobType.HYBRID);
        job.setLocation("Bengaluru");
        job.setSalary("$130k");
        job.setStatus(JobStatus.OPEN);
        job.setRequiredSkills(List.of("Java", "MongoDB"));
        job.setCreatedAt(createdAt);
        job.setUpdatedAt(updatedAt);

        org.bson.Document jobDoc = new org.bson.Document();
        converter.write(job, jobDoc);
        assertEquals(job.getJobId(), jobDoc.get("_id"));
        assertEquals(company.getCompanyId(), jobDoc.get("companyId"));
        assertEquals(recruiterId, jobDoc.get("recruiterId"));
        assertEquals("HYBRID", jobDoc.getString("jobType"));
        assertEquals("OPEN", jobDoc.getString("status"));

        Job readJob = converter.read(Job.class, jobDoc);
        assertEquals(job.getJobId(), readJob.getJobId());
        assertEquals(company.getCompanyId(), readJob.getCompanyId());
        assertEquals(recruiterId, readJob.getRecruiterId());
        assertEquals(JobType.HYBRID, readJob.getJobType());
        assertEquals(JobStatus.OPEN, readJob.getStatus());
        assertEquals(List.of("Java", "MongoDB"), readJob.getRequiredSkills());
        assertEquals(createdAt, readJob.getCreatedAt());
        assertEquals(updatedAt, readJob.getUpdatedAt());
    }

    private void assertMongoRepositoryTypes(Class<?> repoInterface, Class<?> expectedEntity, Class<?> expectedId) {
        Type[] genericInterfaces = repoInterface.getGenericInterfaces();
        ParameterizedType mongoRepoType = null;
        for (Type type : genericInterfaces) {
            if (type instanceof ParameterizedType pt && pt.getRawType().equals(MongoRepository.class)) {
                mongoRepoType = pt;
                break;
            }
        }
        assertNotNull(mongoRepoType, () -> repoInterface.getSimpleName() + " must extend MongoRepository");
        assertEquals(expectedEntity, mongoRepoType.getActualTypeArguments()[0]);
        assertEquals(expectedId, mongoRepoType.getActualTypeArguments()[1]);
    }
}
