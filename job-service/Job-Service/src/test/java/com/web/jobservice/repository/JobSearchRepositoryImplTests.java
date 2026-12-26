package com.web.jobservice.repository;

import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.entity.Job;
import com.web.jobservice.entity.JobStatus;
import com.web.jobservice.entity.JobType;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobSearchRepositoryImplTests {

    @Mock
    private MongoTemplate mongoTemplate;

    private JobSearchRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new JobSearchRepositoryImpl(mongoTemplate);
    }

    @Test
    void emptyCriteriaBuildsEmptyFilterAndSkipsFindWhenCountIsZero() {
        JobSearchCriteriaDto criteria = new JobSearchCriteriaDto();
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));

        when(mongoTemplate.count(any(Query.class), eq(Job.class))).thenReturn(0L);

        Page<Job> result = repository.searchJobs(criteria, pageable);

        assertEquals(0, result.getTotalElements());
        assertTrue(result.getContent().isEmpty());
        verify(mongoTemplate, never()).find(any(Query.class), eq(Job.class));

        Document queryDoc = repository.buildQuery(criteria).getQueryObject();
        assertTrue(queryDoc.isEmpty());
    }

    @Test
    void combinedFiltersBuildMongoCriteriaWithEscapedRegexAndPagination() {
        UUID companyId = UUID.randomUUID();
        UUID recruiterId = UUID.randomUUID();

        JobSearchCriteriaDto criteria = new JobSearchCriteriaDto();
        criteria.setCompanyId(companyId);
        criteria.setRecruiterId(recruiterId);
        criteria.setStatus(JobStatus.OPEN);
        criteria.setJobType(JobType.FULL_TIME);
        criteria.setLocation("Bengaluru (HQ)");
        criteria.setSearch("Java+Spring");
        criteria.setSkills(List.of("C++", "Node.js", "   "));

        Pageable pageable = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "title"));
        Job matchedJob = new Job();
        matchedJob.setCompanyId(companyId);
        matchedJob.setRecruiterId(recruiterId);

        when(mongoTemplate.count(any(Query.class), eq(Job.class))).thenReturn(12L);
        when(mongoTemplate.find(any(Query.class), eq(Job.class))).thenReturn(List.of(matchedJob));

        Page<Job> page = repository.searchJobs(criteria, pageable);

        assertEquals(12L, page.getTotalElements());
        assertEquals(1, page.getNumber());
        assertEquals(5, page.getSize());
        assertEquals(3, page.getTotalPages());
        assertEquals(1, page.getContent().size());

        ArgumentCaptor<Query> findQueryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(findQueryCaptor.capture(), eq(Job.class));

        Query executed = findQueryCaptor.getValue();
        assertEquals(5L, executed.getSkip());
        assertEquals(5, executed.getLimit());
        assertEquals(Document.parse("{\"title\": 1}"), executed.getSortObject());

        String queryString = executed.getQueryObject().toString();
        assertTrue(queryString.contains(companyId.toString()));
        assertTrue(queryString.contains(recruiterId.toString()));
        assertTrue(queryString.contains("OPEN"));
        assertTrue(queryString.contains("FULL_TIME"));
        assertTrue(queryString.contains("\\QBengaluru (HQ)\\E"));
        assertTrue(queryString.contains("\\QJava+Spring\\E"));
        assertTrue(queryString.contains("^\\QC++\\E$"));
        assertTrue(queryString.contains("^\\QNode.js\\E$"));
        assertTrue(queryString.contains("$or"));
        assertTrue(queryString.contains("title"));
        assertTrue(queryString.contains("description"));
    }

    @Test
    void blankLocationSearchAndSkillsAreIgnored() {
        JobSearchCriteriaDto criteria = new JobSearchCriteriaDto();
        criteria.setLocation("   ");
        criteria.setSearch("");
        criteria.setSkills(List.of(" ", ""));

        Document queryDoc = repository.buildQuery(criteria).getQueryObject();
        assertTrue(queryDoc.isEmpty());
    }

    @Test
    void singleCompanyIdAndRecruiterIdFiltersBuildExactCriteria() {
        UUID companyId = UUID.randomUUID();
        JobSearchCriteriaDto byCompany = new JobSearchCriteriaDto();
        byCompany.setCompanyId(companyId);

        String companyQuery = repository.buildQuery(byCompany).getQueryObject().toString();
        assertTrue(companyQuery.contains("companyId=" + companyId));
        assertTrue(!companyQuery.contains("recruiterId"));

        UUID recruiterId = UUID.randomUUID();
        JobSearchCriteriaDto byRecruiter = new JobSearchCriteriaDto();
        byRecruiter.setRecruiterId(recruiterId);

        String recruiterQuery = repository.buildQuery(byRecruiter).getQueryObject().toString();
        assertTrue(recruiterQuery.contains("recruiterId=" + recruiterId));
        assertTrue(!recruiterQuery.contains("companyId"));
    }

    @Test
    void paginationBoundariesComputeFirstLastAndTotalPages() {
        JobSearchCriteriaDto criteria = new JobSearchCriteriaDto();
        Job job = new Job();

        when(mongoTemplate.count(any(Query.class), eq(Job.class))).thenReturn(11L);
        when(mongoTemplate.find(any(Query.class), eq(Job.class))).thenReturn(List.of(job));

        Page<Job> firstPage = repository.searchJobs(criteria, PageRequest.of(0, 5));
        assertTrue(firstPage.isFirst());
        assertTrue(!firstPage.isLast());
        assertEquals(3, firstPage.getTotalPages());

        Page<Job> lastPage = repository.searchJobs(criteria, PageRequest.of(2, 5));
        assertTrue(!lastPage.isFirst());
        assertTrue(lastPage.isLast());
        assertEquals(3, lastPage.getTotalPages());
    }
}
